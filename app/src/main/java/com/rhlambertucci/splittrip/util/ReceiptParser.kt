package com.rhlambertucci.splittrip.util

/**
 * Extracts item names, prices, and optional receipt total from ML Kit OCR text lines.
 */
object ReceiptParser {

    data class ParsedReceiptLine(
        val name: String,
        val price: Double
    )

    data class ParsedReceiptResult(
        val items: List<ParsedReceiptLine>,
        val detectedTotal: Double?
    )

    private val priceRegex = Regex("""(\d{1,6}[.,]\d{2})""")
    private val ignoredKeywords = listOf(
        "total", "subtotal", "troco", "dinheiro", "pix", "cnpj", "cpf",
        "pagamento", "valor", "cartao", "cartão", "credito", "crédito",
        "debito", "débito", "desconto", "tributos", "icms", "coo", "ecf"
    )

    fun parse(text: String): ParsedReceiptResult {
        val lines = text.split("\n")
        val items = mutableListOf<ParsedReceiptLine>()
        var detectedTotal: Double? = null

        for (rawLine in lines) {
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty()) continue

            val lower = trimmed.lowercase()
            val matches = priceRegex.findAll(trimmed).toList()
            val lastMatch = matches.lastOrNull() ?: continue
            val price = TripDateUtil.parseDecimalInput(lastMatch.value) ?: continue
            if (price <= 0.0) continue

            if (lower.contains("total") && !lower.contains("subtotal")) {
                detectedTotal = maxOf(detectedTotal ?: 0.0, price)
                continue
            }

            if (ignoredKeywords.any { lower.contains(it) }) {
                continue
            }

            var name = trimmed.substring(0, lastMatch.range.first).trim()
            if (name.isEmpty()) {
                name = trimmed.replace(lastMatch.value, "").trim()
            }
            name = name
                .replace(Regex("""^\d{1,4}\s*x?\s*"""), "")
                .replace(Regex("""^[R$*\-\s.,]+"""), "")
                .replace(Regex("""[R$*\-\s.,]+$"""), "")
                .trim()

            if (name.length >= 2) {
                items += ParsedReceiptLine(name = name, price = price)
            }
        }

        val fallbackTotal = detectedTotal ?: items.sumOf { it.price }.takeIf { it > 0.0 }
        return ParsedReceiptResult(items = items, detectedTotal = fallbackTotal)
    }
}
