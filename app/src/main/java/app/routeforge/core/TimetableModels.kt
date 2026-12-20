package app.routeforge.core

data class Departure(
    val time: String,
    val serviceLabel: String? = null,
    val note: String? = null
)

data class Stop(
    val name: String,
    val departures: List<Departure>
)

data class Route(
    val id: String,
    val title: String,
    val stops: List<Stop>,
    val sourceUpdatedAt: String? = null
)

enum class DiagnosticLevel { WARNING, ERROR }

data class ParseDiagnostic(
    val level: DiagnosticLevel,
    val line: Int,
    val message: String
)

data class ParseResult(
    val route: Route?,
    val diagnostics: List<ParseDiagnostic>
) {
    val isSuccessful: Boolean get() = route != null && diagnostics.none { it.level == DiagnosticLevel.ERROR }
}
