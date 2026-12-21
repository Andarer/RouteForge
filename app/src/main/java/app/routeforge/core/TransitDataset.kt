package app.routeforge.core

/**
 * Platform-independent normalized timetable model.
 * Unknown calendars remain null. GTFS times may exceed 24:00 (up to 47:59:59).
 */
data class SourceDocumentRef(
    val fileName: String,
    val sourceUpdatedAt: String? = null,
    val importedAtEpochMillis: Long,
    val sha256: String? = null
)

data class TransitStop(
    val stopId: String,
    val name: String,
    val latitude: Double? = null,
    val longitude: Double? = null
)

data class TransitRoute(val routeId: String, val title: String, val shortName: String? = null)

data class ServiceException(val date: String, val operates: Boolean)

data class ServiceCalendar(
    /** ISO weekday numbers: Monday=1 ... Sunday=7; null means unknown. */
    val operatingDays: Set<Int>? = null,
    val startDate: String? = null,
    val endDate: String? = null,
    val exceptions: List<ServiceException> = emptyList()
)

data class TransitService(val serviceId: String, val calendar: ServiceCalendar)

data class TransitStopTime(
    val stopId: String,
    val sequence: Int,
    val departureTime: String,
    val arrivalTime: String? = null
)

data class TransitTrip(
    val tripId: String,
    val routeId: String,
    val serviceId: String,
    val stopTimes: List<TransitStopTime>
)

data class TransitDataset(
    val schemaVersion: Int = 1,
    val source: SourceDocumentRef,
    val routes: List<TransitRoute>,
    val stops: List<TransitStop>,
    val services: List<TransitService>,
    val trips: List<TransitTrip>
)

enum class DataIssueLevel { WARNING, ERROR }
data class DataIssue(val level: DataIssueLevel, val path: String, val message: String)

data class DatasetValidationResult(val issues: List<DataIssue>) {
    val isValid: Boolean get() = issues.none { it.level == DataIssueLevel.ERROR }
    val errors: List<DataIssue> get() = issues.filter { it.level == DataIssueLevel.ERROR }
    val warnings: List<DataIssue> get() = issues.filter { it.level == DataIssueLevel.WARNING }
}

/** Deterministic validator; it never repairs or invents timetable data. */
object DatasetValidator {
    private val idPattern = Regex("^[\\p{L}\\p{N}_.:-]{1,96}$")
    private val gtfsTimePattern = Regex("^(\\d{1,2}|[1-4]\\d):[0-5]\\d:[0-5]\\d$")

    fun validate(dataset: TransitDataset): DatasetValidationResult {
        val issues = mutableListOf<DataIssue>()
        fun error(path: String, message: String) {
            issues += DataIssue(DataIssueLevel.ERROR, path, message)
        }
        fun warning(path: String, message: String) {
            issues += DataIssue(DataIssueLevel.WARNING, path, message)
        }
        fun <T> duplicates(items: List<T>, id: (T) -> String, path: String) {
            items.groupBy(id).filterValues { it.size > 1 }.keys.forEach {
                error(path, "Повторяется идентификатор: $it")
            }
        }

        if (dataset.schemaVersion != 1) error("schemaVersion", "Неподдерживаемая версия схемы")
        if (dataset.source.fileName.isBlank() || dataset.source.fileName.length > 240) {
            error("source.fileName", "Некорректное имя исходного документа")
        }
        if (dataset.source.importedAtEpochMillis < 0) error("source.importedAtEpochMillis", "Время импорта не может быть отрицательным")
        dataset.source.sha256?.let {
            if (!Regex("^[a-fA-F0-9]{64}$").matches(it)) error("source.sha256", "Ожидается SHA-256 из 64 шестнадцатеричных символов")
        }

        duplicates(dataset.routes, TransitRoute::routeId, "routes")
        duplicates(dataset.stops, TransitStop::stopId, "stops")
        duplicates(dataset.services, TransitService::serviceId, "services")
        duplicates(dataset.trips, TransitTrip::tripId, "trips")

        dataset.routes.forEachIndexed { index, route ->
            val path = "routes[$index]"
            if (!idPattern.matches(route.routeId)) error("$path.routeId", "Некорректный идентификатор маршрута")
            if (route.title.isBlank() || route.title.length > 160) error("$path.title", "Название маршрута должно содержать от 1 до 160 символов")
        }
        dataset.stops.forEachIndexed { index, stop ->
            val path = "stops[$index]"
            if (!idPattern.matches(stop.stopId)) error("$path.stopId", "Некорректный идентификатор остановки")
            if (stop.name.isBlank() || stop.name.length > 160) error("$path.name", "Название остановки должно содержать от 1 до 160 символов")
            if ((stop.latitude == null) != (stop.longitude == null)) {
                error(path, "Координаты должны быть заданы парой")
            } else if (stop.latitude != null && stop.longitude != null &&
                (stop.latitude !in -90.0..90.0 || stop.longitude !in -180.0..180.0 ||
                    stop.latitude.isNaN() || stop.longitude.isNaN() ||
                    stop.latitude.isInfinite() || stop.longitude.isInfinite())
            ) {
                error(path, "Координаты вне допустимого диапазона")
            }
        }

        dataset.services.forEachIndexed { index, service ->
            val path = "services[$index]"
            if (!idPattern.matches(service.serviceId)) error("$path.serviceId", "Некорректный идентификатор календаря")
            validateCalendar(service.calendar, path, ::error)
        }

        val routeIds = dataset.routes.map { it.routeId }.toSet()
        val stopIds = dataset.stops.map { it.stopId }.toSet()
        val serviceIds = dataset.services.map { it.serviceId }.toSet()
        dataset.trips.forEachIndexed { index, trip ->
            val path = "trips[$index]"
            if (!idPattern.matches(trip.tripId)) error("$path.tripId", "Некорректный идентификатор рейса")
            if (trip.routeId !in routeIds) error("$path.routeId", "Отсутствует маршрут ${trip.routeId}")
            if (trip.serviceId !in serviceIds) error("$path.serviceId", "Отсутствует календарь ${trip.serviceId}")
            if (trip.stopTimes.isEmpty()) error("$path.stopTimes", "У рейса нет остановок")
            var previousSequence: Int? = null
            var previousDepartureTime: String? = null
            trip.stopTimes.forEachIndexed { stopIndex, stopTime ->
                val stopPath = "$path.stopTimes[$stopIndex]"
                if (stopTime.stopId !in stopIds) error("$stopPath.stopId", "Не найдена остановка ${stopTime.stopId}")
                if (stopTime.sequence < 0) error("$stopPath.sequence", "Порядок остановки не может быть отрицательным")
                if (previousSequence != null && stopTime.sequence <= previousSequence!!) {
                    error("$stopPath.sequence", "Порядок остановок должен строго возрастать")
                }
                previousSequence = stopTime.sequence
                if (!isValidGtfsTime(stopTime.departureTime)) error("$stopPath.departureTime", "Некорректное время отправления")
                stopTime.arrivalTime?.let {
                    if (!isValidGtfsTime(it)) error("$stopPath.arrivalTime", "Некорректное время прибытия")
                    else if (isValidGtfsTime(stopTime.departureTime) && compareGtfsTime(it, stopTime.departureTime) > 0) {
                        error("$stopPath.arrivalTime", "Прибытие позже отправления на той же остановке")
                    }
                }
                if (previousDepartureTime != null && isValidGtfsTime(stopTime.departureTime) &&
                    compareGtfsTime(stopTime.departureTime, previousDepartureTime!!) < 0
                ) {
                    error("$stopPath.departureTime", "Время отправления раньше предыдущей остановки")
                }
                if (previousDepartureTime != null && stopTime.arrivalTime != null &&
                    isValidGtfsTime(stopTime.arrivalTime) && compareGtfsTime(stopTime.arrivalTime, previousDepartureTime!!) < 0
                ) {
                    error("$stopPath.arrivalTime", "Время прибытия раньше отправления на предыдущей остановке")
                }
                if (isValidGtfsTime(stopTime.departureTime)) previousDepartureTime = stopTime.departureTime
            }
        }
        if (dataset.routes.isEmpty()) warning("routes", "Набор данных не содержит маршрутов")
        if (dataset.trips.isEmpty()) warning("trips", "Набор данных не содержит рейсов")
        return DatasetValidationResult(issues)
    }

    private fun validateCalendar(calendar: ServiceCalendar, path: String, error: (String, String) -> Unit) {
        calendar.operatingDays?.forEach {
            if (it !in 1..7) error("$path.calendar.operatingDays", "Дни недели задаются числами от 1 до 7")
        }
        val start = calendar.startDate
        val end = calendar.endDate
        if (start != null && !isValidIsoDate(start)) error("$path.calendar.startDate", "Ожидается корректная дата ГГГГ-ММ-ДД")
        if (end != null && !isValidIsoDate(end)) error("$path.calendar.endDate", "Ожидается корректная дата ГГГГ-ММ-ДД")
        if (start != null && end != null && isValidIsoDate(start) && isValidIsoDate(end) && start > end) {
            error("$path.calendar", "Дата начала периода позже даты окончания")
        }
        val duplicateExceptionDates = calendar.exceptions.groupBy { it.date }.filterValues { it.size > 1 }.keys
        duplicateExceptionDates.forEach {
            error("$path.calendar.exceptions", "Повторяется дата исключения: $it")
        }
        calendar.exceptions.forEachIndexed { index, exception ->
            if (!isValidIsoDate(exception.date)) error("$path.calendar.exceptions[$index].date", "Некорректная дата исключения")
        }
    }

    private fun isValidGtfsTime(value: String): Boolean {
        if (!gtfsTimePattern.matches(value)) return false
        val hour = value.substringBefore(':').toIntOrNull() ?: return false
        return hour in 0..47
    }

    private fun compareGtfsTime(first: String, second: String): Int {
        fun seconds(value: String): Int {
            val parts = value.split(':').map { it.toInt() }
            return parts[0] * 3600 + parts[1] * 60 + parts[2]
        }
        return seconds(first).compareTo(seconds(second))
    }

    private fun isValidIsoDate(value: String): Boolean {
        if (!Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(value)) return false
        val year = value.substring(0, 4).toInt()
        val month = value.substring(5, 7).toInt()
        val day = value.substring(8, 10).toInt()
        if (year !in 1..9999 || month !in 1..12) return false
        val leap = year % 4 == 0 && (year % 100 != 0 || year % 400 == 0)
        val days = when (month) {
            2 -> if (leap) 29 else 28
            4, 6, 9, 11 -> 30
            else -> 31
        }
        return day in 1..days
    }
}
