package app.routeforge.core

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * Local persistence for the normalized transit model.
 *
 * Dataset replacement is atomic: validation happens before the transaction, then the
 * previous snapshot is replaced as one unit. The class is deliberately not wired to
 * the legacy WebView store yet; that migration requires an explicit import/rollback flow.
 */
class TransitDatabase(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DATABASE_NAME, null, DATABASE_VERSION) {

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE source_documents (
                id INTEGER PRIMARY KEY CHECK (id = 1),
                file_name TEXT NOT NULL,
                source_updated_at TEXT,
                imported_at_epoch_millis INTEGER NOT NULL,
                sha256 TEXT
            )
        """.trimIndent())
        db.execSQL("""
            CREATE TABLE routes (
                route_id TEXT PRIMARY KEY NOT NULL,
                title TEXT NOT NULL,
                short_name TEXT
            )
        """.trimIndent())
        db.execSQL("""
            CREATE TABLE stops (
                stop_id TEXT PRIMARY KEY NOT NULL,
                name TEXT NOT NULL,
                latitude REAL,
                longitude REAL,
                CHECK ((latitude IS NULL AND longitude IS NULL) OR
                       (latitude IS NOT NULL AND longitude IS NOT NULL AND
                        latitude BETWEEN -90 AND 90 AND longitude BETWEEN -180 AND 180))
            )
        """.trimIndent())
        db.execSQL("""
            CREATE TABLE services (
                service_id TEXT PRIMARY KEY NOT NULL,
                operating_days TEXT,
                start_date TEXT,
                end_date TEXT
            )
        """.trimIndent())
        db.execSQL("""
            CREATE TABLE service_exceptions (
                service_id TEXT NOT NULL,
                service_date TEXT NOT NULL,
                operates INTEGER NOT NULL CHECK (operates IN (0, 1)),
                PRIMARY KEY (service_id, service_date),
                FOREIGN KEY (service_id) REFERENCES services(service_id) ON DELETE CASCADE
            )
        """.trimIndent())
        db.execSQL("""
            CREATE TABLE trips (
                trip_id TEXT PRIMARY KEY NOT NULL,
                route_id TEXT NOT NULL,
                service_id TEXT NOT NULL,
                FOREIGN KEY (route_id) REFERENCES routes(route_id),
                FOREIGN KEY (service_id) REFERENCES services(service_id)
            )
        """.trimIndent())
        db.execSQL("""
            CREATE TABLE stop_times (
                trip_id TEXT NOT NULL,
                stop_id TEXT NOT NULL,
                stop_sequence INTEGER NOT NULL CHECK (stop_sequence >= 0),
                departure_time TEXT NOT NULL,
                arrival_time TEXT,
                PRIMARY KEY (trip_id, stop_sequence),
                FOREIGN KEY (trip_id) REFERENCES trips(trip_id) ON DELETE CASCADE,
                FOREIGN KEY (stop_id) REFERENCES stops(stop_id)
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX idx_stop_times_stop ON stop_times(stop_id)")
        db.execSQL("CREATE INDEX idx_trips_route ON trips(route_id)")
        createImportedDocumentsTable(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2 && newVersion >= 2) createImportedDocumentsTable(db)
        if (newVersion > 2) {
            throw IllegalStateException("No safe migration from database $oldVersion to $newVersion")
        }
    }

    private fun createImportedDocumentsTable(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS imported_documents (
                route_id TEXT PRIMARY KEY NOT NULL,
                source_name TEXT NOT NULL,
                imported_at_epoch_millis INTEGER NOT NULL,
                markdown TEXT NOT NULL CHECK (length(markdown) <= 5242880)
            )
        """.trimIndent())
    }

    /** Keep the original source document; do not invent GTFS trip/calendar semantics. */
    @Synchronized
    fun saveImportedDocument(routeId: String, sourceName: String, markdown: String) {
        require(routeId.matches(Regex("[A-Za-z0-9_-]{1,32}"))) { "Invalid route ID" }
        require(sourceName.isNotBlank() && sourceName.length <= 255) { "Invalid source filename" }
        require(markdown.toByteArray(Charsets.UTF_8).size <= 5 * 1024 * 1024) {
            "Markdown exceeds 5 MB"
        }
        writableDatabase.insertWithOnConflict("imported_documents", null, ContentValues().apply {
            put("route_id", routeId)
            put("source_name", sourceName)
            put("imported_at_epoch_millis", System.currentTimeMillis())
            put("markdown", markdown)
        }, SQLiteDatabase.CONFLICT_REPLACE)
    }

    @Synchronized
    fun readImportedDocuments(): List<String> {
        val documents = mutableListOf<String>()
        readableDatabase.rawQuery(
            "SELECT markdown FROM imported_documents ORDER BY route_id", null
        ).use { cursor ->
            while (cursor.moveToNext()) documents += cursor.getString(0)
        }
        return documents
    }

    override fun onDowngrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        throw IllegalStateException("Database downgrade is not supported")
    }

    /** Validates and atomically replaces the single locally stored dataset. */
    @Synchronized
    fun replaceDataset(dataset: TransitDataset): DatasetValidationResult {
        val validation = DatasetValidator.validate(dataset)
        if (!validation.isValid) return validation

        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("service_exceptions", null, null)
            db.delete("stop_times", null, null)
            db.delete("trips", null, null)
            db.delete("services", null, null)
            db.delete("stops", null, null)
            db.delete("routes", null, null)
            db.delete("source_documents", null, null)

            db.insertOrThrow("source_documents", null, ContentValues().apply {
                put("id", 1)
                put("file_name", dataset.source.fileName)
                putNullable("source_updated_at", dataset.source.sourceUpdatedAt)
                put("imported_at_epoch_millis", dataset.source.importedAtEpochMillis)
                putNullable("sha256", dataset.source.sha256)
            })
            dataset.routes.forEach { route ->
                db.insertOrThrow("routes", null, ContentValues().apply {
                    put("route_id", route.routeId)
                    put("title", route.title)
                    putNullable("short_name", route.shortName)
                })
            }
            dataset.stops.forEach { stop ->
                db.insertOrThrow("stops", null, ContentValues().apply {
                    put("stop_id", stop.stopId)
                    put("name", stop.name)
                    if (stop.latitude == null) putNull("latitude") else put("latitude", stop.latitude)
                    if (stop.longitude == null) putNull("longitude") else put("longitude", stop.longitude)
                })
            }
            dataset.services.forEach { service ->
                db.insertOrThrow("services", null, ContentValues().apply {
                    put("service_id", service.serviceId)
                    putNullable("operating_days", service.calendar.operatingDays
                        ?.sorted()?.joinToString(","))
                    putNullable("start_date", service.calendar.startDate)
                    putNullable("end_date", service.calendar.endDate)
                })
                service.calendar.exceptions.forEach { exception ->
                    db.insertOrThrow("service_exceptions", null, ContentValues().apply {
                        put("service_id", service.serviceId)
                        put("service_date", exception.date)
                        put("operates", if (exception.operates) 1 else 0)
                    })
                }
            }
            dataset.trips.forEach { trip ->
                db.insertOrThrow("trips", null, ContentValues().apply {
                    put("trip_id", trip.tripId)
                    put("route_id", trip.routeId)
                    put("service_id", trip.serviceId)
                })
                trip.stopTimes.forEach { stopTime ->
                    db.insertOrThrow("stop_times", null, ContentValues().apply {
                        put("trip_id", trip.tripId)
                        put("stop_id", stopTime.stopId)
                        put("stop_sequence", stopTime.sequence)
                        put("departure_time", stopTime.departureTime)
                        putNullable("arrival_time", stopTime.arrivalTime)
                    })
                }
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return validation
    }

    /** Returns null when no dataset has been stored. */
    @Synchronized
    fun readDataset(): TransitDataset? {
        val db = readableDatabase
        // Keep all table reads on one SQLite snapshot while another database instance may write.
        db.beginTransactionNonExclusive()
        try {
        val source = db.rawQuery(
            "SELECT file_name, source_updated_at, imported_at_epoch_millis, sha256 FROM source_documents WHERE id = 1",
            null
        ).use { cursor ->
            if (!cursor.moveToFirst()) return null
            SourceDocumentRef(
                fileName = cursor.getString(0),
                sourceUpdatedAt = cursor.stringOrNull(1),
                importedAtEpochMillis = cursor.getLong(2),
                sha256 = cursor.stringOrNull(3)
            )
        }

        val routes = mutableListOf<TransitRoute>()
        db.rawQuery("SELECT route_id, title, short_name FROM routes ORDER BY route_id", null).use { c ->
            while (c.moveToNext()) routes += TransitRoute(c.getString(0), c.getString(1), c.stringOrNull(2))
        }
        val stops = mutableListOf<TransitStop>()
        db.rawQuery("SELECT stop_id, name, latitude, longitude FROM stops ORDER BY stop_id", null).use { c ->
            while (c.moveToNext()) stops += TransitStop(
                c.getString(0), c.getString(1),
                if (c.isNull(2)) null else c.getDouble(2),
                if (c.isNull(3)) null else c.getDouble(3)
            )
        }
        val services = mutableListOf<TransitService>()
        db.rawQuery("SELECT service_id, operating_days, start_date, end_date FROM services ORDER BY service_id", null).use { c ->
            while (c.moveToNext()) {
                val serviceId = c.getString(0)
                val exceptions = mutableListOf<ServiceException>()
                db.rawQuery(
                    "SELECT service_date, operates FROM service_exceptions WHERE service_id = ? ORDER BY service_date",
                    arrayOf(serviceId)
                ).use { e ->
                    while (e.moveToNext()) exceptions += ServiceException(e.getString(0), e.getInt(1) == 1)
                }
                val days = c.stringOrNull(1)?.split(",")?.mapNotNull { it.toIntOrNull() }?.toSet()
                services += TransitService(serviceId, ServiceCalendar(days, c.stringOrNull(2), c.stringOrNull(3), exceptions))
            }
        }
        val trips = mutableListOf<TransitTrip>()
        db.rawQuery("SELECT trip_id, route_id, service_id FROM trips ORDER BY trip_id", null).use { c ->
            while (c.moveToNext()) {
                val tripId = c.getString(0)
                val stopTimes = mutableListOf<TransitStopTime>()
                db.rawQuery(
                    "SELECT stop_id, stop_sequence, departure_time, arrival_time FROM stop_times WHERE trip_id = ? ORDER BY stop_sequence",
                    arrayOf(tripId)
                ).use { s ->
                    while (s.moveToNext()) stopTimes += TransitStopTime(
                        s.getString(0), s.getInt(1), s.getString(2), s.stringOrNull(3)
                    )
                }
                trips += TransitTrip(tripId, c.getString(1), c.getString(2), stopTimes)
            }
        }
        val dataset = TransitDataset(source = source, routes = routes, stops = stops, services = services, trips = trips)
        db.setTransactionSuccessful()
        return dataset
        } finally {
            db.endTransaction()
        }
    }

    private fun ContentValues.putNullable(key: String, value: String?) {
        if (value == null) putNull(key) else put(key, value)
    }

    private fun android.database.Cursor.stringOrNull(index: Int): String? =
        if (isNull(index)) null else getString(index)

    companion object {
        private const val DATABASE_NAME = "routeforge.db"
        private const val DATABASE_VERSION = 2
    }
}
