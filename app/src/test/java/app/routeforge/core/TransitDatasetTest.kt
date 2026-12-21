package app.routeforge.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TransitDatasetTest {
    private fun validDataset(
        calendar: ServiceCalendar = ServiceCalendar(operatingDays = setOf(1, 2, 3, 4, 5)),
        departure: String = "08:15:00"
    ) = TransitDataset(
        source = SourceDocumentRef(
            fileName = "sample-gtfs",
            sourceUpdatedAt = "2026-12-20",
            importedAtEpochMillis = 1_800_000_000_000,
            sha256 = "a".repeat(64)
        ),
        routes = listOf(TransitRoute("r-1", "Тестовый маршрут", "1")),
        stops = listOf(
            TransitStop("s-1", "Первая остановка", 48.5, 35.0),
            TransitStop("s-2", "Вторая остановка")
        ),
        services = listOf(TransitService("weekday", calendar)),
        trips = listOf(
            TransitTrip(
                "trip-1", "r-1", "weekday",
                listOf(
                    TransitStopTime("s-1", 1, departure, if (departure.startsWith("25:")) "25:10:00" else "08:10:00"),
                    TransitStopTime("s-2", 2, if (departure.startsWith("25:")) "25:30:00" else "08:30:00")
                )
            )
        )
    )

    @Test
    fun acceptsConsistentNormalizedDataset() {
        val result = DatasetValidator.validate(validDataset())
        assertTrue(result.isValid)
        assertTrue(result.errors.isEmpty())
    }

    @Test
    fun unknownOperatingCalendarRemainsUnknownAndValid() {
        val dataset = validDataset(calendar = ServiceCalendar())
        val result = DatasetValidator.validate(dataset)
        assertTrue(result.isValid)
        assertEquals(null, dataset.services.single().calendar.operatingDays)
    }

    @Test
    fun acceptsGtfsServiceTimesAfterMidnight() {
        assertTrue(DatasetValidator.validate(validDataset(departure = "25:15:00")).isValid)
    }

    @Test
    fun rejectsGtfsTimesBeyondFortySevenHours() {
        val result = DatasetValidator.validate(validDataset(departure = "48:00:00"))
        assertFalse(result.isValid)
        assertTrue(result.errors.any { it.path.endsWith("departureTime") })
    }

    @Test
    fun rejectsMissingReferencesAndNonIncreasingStopSequence() {
        val base = validDataset()
        val invalidTrip = base.trips.single().copy(
            routeId = "missing-route",
            serviceId = "missing-service",
            stopTimes = listOf(
                TransitStopTime("missing-stop", 2, "08:00:00"),
                TransitStopTime("s-1", 2, "08:05:00")
            )
        )
        val result = DatasetValidator.validate(base.copy(trips = listOf(invalidTrip)))
        assertFalse(result.isValid)
        assertTrue(result.errors.any { it.message.contains("Отсутствует маршрут") })
        assertTrue(result.errors.any { it.message.contains("Отсутствует календарь") })
        assertTrue(result.errors.any { it.message.contains("Не найдена остановка") })
        assertTrue(result.errors.any { it.message.contains("строго возрастать") })
    }

    @Test
    fun rejectsInvalidCalendarDatesAndWeekdays() {
        val calendar = ServiceCalendar(
            operatingDays = setOf(0, 8),
            startDate = "2026-02-29",
            endDate = "2026-01-01",
            exceptions = listOf(ServiceException("2026-13-01", true))
        )
        val result = DatasetValidator.validate(validDataset(calendar))
        assertFalse(result.isValid)
        assertTrue(result.errors.size >= 4)
    }

    @Test
    fun rejectsInvalidCoordinatePairAndHash() {
        val base = validDataset()
        val invalid = base.copy(
            source = base.source.copy(sha256 = "not-a-hash"),
            stops = listOf(TransitStop("s-1", "Неверные координаты", 91.0, null))
        )
        val result = DatasetValidator.validate(invalid)
        assertFalse(result.isValid)
        assertTrue(result.errors.any { it.path == "source.sha256" })
        assertTrue(result.errors.any { it.message.contains("парой") })
    }

    @Test
    fun rejectsTimeTravelBetweenStopsAndArrivalAfterDeparture() {
        val base = validDataset()
        val trip = base.trips.single().copy(
            stopTimes = listOf(
                TransitStopTime("s-1", 1, "08:15:00", "08:20:00"),
                TransitStopTime("s-2", 2, "08:10:00", "08:05:00")
            )
        )
        val result = DatasetValidator.validate(base.copy(trips = listOf(trip)))
        assertFalse(result.isValid)
        assertTrue(result.errors.any { it.message.contains("Прибытие позже отправления") })
        assertTrue(result.errors.any { it.message.contains("раньше предыдущей остановки") })
    }

    @Test
    fun rejectsDuplicateCalendarExceptions() {
        val calendar = ServiceCalendar(
            exceptions = listOf(
                ServiceException("2026-12-25", false),
                ServiceException("2026-12-25", true)
            )
        )
        val result = DatasetValidator.validate(validDataset(calendar))
        assertFalse(result.isValid)
        assertTrue(result.errors.any { it.message.contains("Повторяется дата исключения") })
    }

    @Test
    fun reportsDuplicateIdentifiers() {
        val base = validDataset()
        val result = DatasetValidator.validate(base.copy(routes = base.routes + base.routes))
        assertFalse(result.isValid)
        assertTrue(result.errors.any { it.message.contains("Повторяется идентификатор") })
    }
}
