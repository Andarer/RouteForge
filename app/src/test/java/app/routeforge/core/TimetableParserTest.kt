package app.routeforge.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Test

class TimetableParserTest {
    @Test
    fun parsesRoute717AndKeepsVehicleNote() {
        val source = """
            # 🚌 Расписание маршрута 717: Новомосковск ↔ Новосёловка
            > Последнее обновление данных: 25 апреля 2025 года, 16:20
            ## ✉️ Новомосковск Пошта
            | Время отправления |
            |-------------------|
            | 06:20 |
            | 07:25 |   -   КЕ7043АР
        """.trimIndent()

        val result = TimetableParser.parse(source)
        assertTrue(result.isSuccessful)
        val route = result.route
        assertNotNull(route)
        assertEquals("717", route!!.id)
        assertEquals("Новомосковск ↔ Новосёловка", route.title)
        assertEquals("06:20", route.stops.first().departures.first().time)
        assertEquals("КЕ7043АР", route.stops.first().departures.last().note)
    }

    @Test
    fun parsesRoute729ServiceLabelsWithoutInterpretingThem() {
        val source = """
            # 🚌 Расписание маршрута 729: Орловщина ↔ Новомосковск
            ## 🛤️ Орловщина
            | Время | Направление |
            |-------|-------------|
            | 5:50  | 1 |
            | 6:30  | 740 |
        """.trimIndent()

        val result = TimetableParser.parse(source)
        assertTrue(result.isSuccessful)
        val departures = result.route!!.stops.single().departures
        assertEquals("05:50", departures[0].time)
        assertEquals("1", departures[0].serviceLabel)
        assertEquals("740", departures[1].serviceLabel)
    }

    @Test
    fun rejectsInvalidTime() {
        val source = """
            # Расписание маршрута 999: Тест
            ## Остановка
            | Время |
            |-------|
            | 25:61 |
        """.trimIndent()

        val result = TimetableParser.parse(source)
        assertTrue(result.route == null)
    }
    @Test
    fun reportsMalformedTimeInsteadOfSilentlyIgnoringRow() {
        val source = """
            # Расписание маршрута 998: Тест
            ## Остановка
            | Время |
            |-------|
            | 7:5 |
        """.trimIndent()

        val result = TimetableParser.parse(source)
        assertFalse(result.isSuccessful)
        assertTrue(result.diagnostics.any { it.level == DiagnosticLevel.ERROR && it.message.contains("ЧЧ:ММ") })
    }

    @Test
    fun extractsDateFromMarkdownLink() {
        val source = """
            # Расписание маршрута 995: Проверка
            > **Последнее обновление данных:** [25 апреля 2025 года, 16:20](#дата)
            ## Остановка
            | Время |
            |-------|
            | 08:10 |
        """.trimIndent()

        val result = TimetableParser.parse(source)
        assertTrue(result.isSuccessful)
        assertEquals("25 апреля 2025 года, 16:20", result.route!!.sourceUpdatedAt)
    }

    @Test
    fun preservesNotesContainingTripleHyphens() {
        val source = """
            # Расписание маршруту 996: Проверка
            ## Остановка
            | Время | Примечание |
            |-------|-------------|
            | 08:20 | — рейс --- уточнение |
        """.trimIndent()

        val result = TimetableParser.parse(source)
        assertTrue(result.isSuccessful)
        assertEquals("996", result.route!!.id)
        assertEquals("Проверка", result.route.title)
        assertEquals("рейс --- уточнение", result.route.stops.single().departures.single().note)
    }

    @Test
    fun warnsAboutExactDuplicateDepartureRows() {
        val source = """
            # Расписание маршрута 997: Тест
            ## Остановка
            | Время | Направление |
            |-------|-------------|
            | 08:10 | 1 |
            | 08:10 | 1 |
        """.trimIndent()

        val result = TimetableParser.parse(source)
        assertTrue(result.isSuccessful)
        assertEquals(2, result.route!!.stops.single().departures.size)
        assertTrue(result.diagnostics.any { it.level == DiagnosticLevel.WARNING && it.message.contains("Повторяется") })
    }
}
