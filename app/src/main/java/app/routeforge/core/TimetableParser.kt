package app.routeforge.core

/**
 * Deterministic parser for the Markdown timetable format used by RouteForge.
 * It preserves service labels and annotations without assigning undocumented meaning.
 */
object TimetableParser {
    private val routeHeading = Regex("^#.*?(?:маршрут(?:а|у)?|route)\\s*(?:№|#)?\\s*(\\d+).*?$", RegexOption.IGNORE_CASE)
    private val timePattern = Regex("^\\s*(\\d{1,2}):(\\d{2})(?=\\s|$|[-–—])")
    private val malformedTimePattern = Regex("^\\s*\\d{1,2}:\\d+")
    private val updatePattern = Regex("(?:последнее обновление данных|обновлено)\\s*:\\s*\\**([^\\n*]+)", RegexOption.IGNORE_CASE)

    fun parse(markdown: String): ParseResult {
        val lines = markdown.replace("\r\n", "\n").replace('\r', '\n').split('\n')
        val diagnostics = mutableListOf<ParseDiagnostic>()
        val headingIndex = lines.indexOfFirst { routeHeading.containsMatchIn(it) }
        if (headingIndex < 0) {
            return ParseResult(null, listOf(ParseDiagnostic(DiagnosticLevel.ERROR, 1, "Не найден заголовок с номером маршрута")))
        }

        val heading = lines[headingIndex].trimStart('#', ' ').trim()
        val id = routeHeading.find(lines[headingIndex])?.groupValues?.get(1)
            ?: return ParseResult(null, listOf(ParseDiagnostic(DiagnosticLevel.ERROR, headingIndex + 1, "Некорректный номер маршрута")))
        val title = heading
            .replace(Regex("^(?:🚌\\s*)?(?:Расписание\\s+)?маршрут(?:а|у)?\\s*(?:№|#)?\\s*\\d+\\s*[:：-]?\\s*", RegexOption.IGNORE_CASE), "")
            .trim()
            .ifBlank { "Маршрут $id" }

        val update = lines.firstNotNullOfOrNull { line ->
            updatePattern.find(line)?.groupValues?.get(1)?.trim()
                ?.replace(Regex("^\\[([^]]+)]\\([^)]*\\)$"), "$1")
                ?.trim('*', ' ')
                ?.takeIf { it.isNotBlank() }
        }
        val stops = mutableListOf<Stop>()
        var currentName: String? = null
        var currentDepartures = mutableListOf<Departure>()
        val currentDepartureKeys = mutableSetOf<String>()

        fun finishStop() {
            val name = currentName?.trim().orEmpty()
            if (name.isNotBlank() && currentDepartures.isNotEmpty()) {
                stops += Stop(name, currentDepartures.toList())
            }
            currentDepartures = mutableListOf()
            currentDepartureKeys.clear()
        }

        lines.forEachIndexed { index, raw ->
            val lineNo = index + 1
            val line = raw.trim()
            if (line.startsWith("## ")) {
                finishStop()
                currentName = line.removePrefix("## ").replace(Regex("<[^>]*>"), "")
                    .replace(Regex("[✉️🛤️🏡🚏✈️]"), "").trim()
                return@forEachIndexed
            }
            if (currentName == null || !line.startsWith("|") || Regex("^\\|\\s*:?-{3,}").containsMatchIn(line)) return@forEachIndexed
            val cells = line.split('|').drop(1).dropLastWhile { it.isBlank() }.map { it.trim() }
            if (cells.isEmpty()) return@forEachIndexed
            val timeMatch = timePattern.find(cells[0])
            if (timeMatch == null) {
                if (malformedTimePattern.containsMatchIn(cells[0])) {
                    diagnostics += ParseDiagnostic(DiagnosticLevel.ERROR, lineNo, "Неверный формат времени: используйте ЧЧ:ММ")
                }
                return@forEachIndexed
            }
            val hour = timeMatch.groupValues[1].toIntOrNull()
            val minute = timeMatch.groupValues[2].toIntOrNull()
            if (hour == null || minute == null || hour !in 0..23 || minute !in 0..59) {
                diagnostics += ParseDiagnostic(DiagnosticLevel.ERROR, lineNo, "Некорректное время отправления")
                return@forEachIndexed
            }
            val time = hour.toString().padStart(2, '0') + ":" + minute.toString().padStart(2, '0')
            val trailing = cells[0].substring(timeMatch.range.last + 1).trim().trim('-', '–', '—', ' ')
            val secondCell = cells.getOrNull(1)?.trim().orEmpty()
            val secondCellIsNote = secondCell.startsWith("-") || secondCell.startsWith("–") || secondCell.startsWith("—")
            val label = secondCell.takeIf { it.isNotBlank() && !secondCellIsNote }
            val cellNote = secondCell.takeIf { secondCellIsNote }?.trim('-', '–', '—', ' ')
            val note = listOfNotNull(trailing.takeIf { it.isNotBlank() }, cellNote?.takeIf { it.isNotBlank() }).joinToString(" · ").ifBlank { null }
            val departure = Departure(time, label, note)
            val duplicateKey = listOf(time, label.orEmpty(), note.orEmpty()).joinToString("|")
            if (!currentDepartureKeys.add(duplicateKey)) {
                diagnostics += ParseDiagnostic(DiagnosticLevel.WARNING, lineNo, "Повторяется полностью одинаковое отправление $time")
            }
            currentDepartures += departure
        }
        finishStop()

        if (stops.isEmpty()) {
            diagnostics += ParseDiagnostic(DiagnosticLevel.ERROR, 1, "Не найдены остановки с отправлениями")
            return ParseResult(null, diagnostics)
        }
        val route = Route(id, title, stops, update)
        return ParseResult(route, diagnostics)
    }
}
