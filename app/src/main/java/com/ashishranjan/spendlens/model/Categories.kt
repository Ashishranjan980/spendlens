package com.ashishranjan.spendlens.model

/** Category names shared by the dictionary, the categoriser and the UI. */
object Cats {
    const val RENT = "Rent & PG"
    const val FOOD = "Food & Dining"
    const val GROCERIES = "Groceries"
    const val TRANSPORT = "Transport"
    const val BILLS = "Bills & Utilities"
    const val SHOPPING = "Shopping"
    const val ENTERTAINMENT = "Entertainment"
    const val HEALTH = "Health & Fitness"
    const val PERSONAL_CARE = "Personal Care"
    const val HOUSEHOLD = "Household Help"
    const val TRAVEL = "Travel"
    const val EDUCATION = "Education"
    const val INSURANCE = "Insurance"
    const val FAMILY = "Family & Friends"
    const val FEES = "Fees & Charges"
    const val OTHER = "Other"

    // Non-spending buckets
    const val SETUP = "Setup & One-time"
    const val TRANSFER = "Transfers"
    const val INVESTMENT = "Investments"
    const val INCOME = "Income"
    const val REFUND = "Refund"
}

/** Everything the user can pick in the category picker. */
object CategoryCatalog {

    val spend: List<CategoryOption> = listOf(
        CategoryOption(Movement.EXPENSE, Cats.RENT, Cats.RENT, "🏠"),
        CategoryOption(Movement.EXPENSE, Cats.FOOD, Cats.FOOD, "🍽️"),
        CategoryOption(Movement.EXPENSE, Cats.GROCERIES, Cats.GROCERIES, "🛒"),
        CategoryOption(Movement.EXPENSE, Cats.TRANSPORT, Cats.TRANSPORT, "🛵"),
        CategoryOption(Movement.EXPENSE, Cats.BILLS, Cats.BILLS, "💡"),
        CategoryOption(Movement.EXPENSE, Cats.SHOPPING, Cats.SHOPPING, "🛍️"),
        CategoryOption(Movement.EXPENSE, Cats.ENTERTAINMENT, Cats.ENTERTAINMENT, "🎬"),
        CategoryOption(Movement.EXPENSE, Cats.HEALTH, Cats.HEALTH, "💊"),
        CategoryOption(Movement.EXPENSE, Cats.PERSONAL_CARE, Cats.PERSONAL_CARE, "💇"),
        CategoryOption(Movement.EXPENSE, Cats.HOUSEHOLD, Cats.HOUSEHOLD, "🧹"),
        CategoryOption(Movement.EXPENSE, Cats.TRAVEL, Cats.TRAVEL, "✈️"),
        CategoryOption(Movement.EXPENSE, Cats.EDUCATION, Cats.EDUCATION, "📚"),
        CategoryOption(Movement.EXPENSE, Cats.INSURANCE, Cats.INSURANCE, "🛡️"),
        CategoryOption(Movement.EXPENSE, Cats.FAMILY, Cats.FAMILY, "👥"),
        CategoryOption(Movement.EXPENSE, Cats.FEES, Cats.FEES, "🧾"),
        CategoryOption(Movement.EXPENSE, Cats.OTHER, Cats.OTHER, "📦"),
    )

    val setup = CategoryOption(
        Movement.ONE_TIME, Cats.SETUP, "One-time / setup",
        "🧳", // deposit, furniture, shifting — excluded from monthly burn
    )
    val transfer = CategoryOption(Movement.TRANSFER, Cats.TRANSFER, "Transfer", "🔁")
    val investment = CategoryOption(Movement.INVESTMENT, Cats.INVESTMENT, "Investment", "📈")
    val income = CategoryOption(Movement.INCOME, Cats.INCOME, "Income", "💰")
    val refund = CategoryOption(Movement.REFUND, Cats.REFUND, "Refund", "↩️")

    /** Options shown when editing a debit. */
    val debitOptions: List<CategoryOption> = spend + listOf(setup, transfer, investment)

    /** Options shown when editing a credit. */
    val creditOptions: List<CategoryOption> = listOf(income, transfer, refund)

    private val all: List<CategoryOption> = spend + listOf(setup, transfer, investment, income, refund)

    fun optionFor(movement: Movement, category: String): CategoryOption {
        return all.firstOrNull { it.movement == movement && it.category == category }
            ?: when (movement) {
                Movement.ONE_TIME -> setup.copy(category = category, label = category)
                Movement.TRANSFER -> transfer.copy(category = category, label = category)
                Movement.INVESTMENT -> investment.copy(category = category, label = category)
                Movement.INCOME -> income.copy(category = category, label = category)
                Movement.REFUND -> refund.copy(category = category, label = category)
                Movement.EXPENSE -> CategoryOption(Movement.EXPENSE, category, category, "📦")
            }
    }

    fun emoji(movement: Movement, category: String): String = optionFor(movement, category).emoji
}
