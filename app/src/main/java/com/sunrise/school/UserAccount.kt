package com.sunrise.school

enum class UserRole {
    ADMIN,
    TEACHER,
    PARENT,
    STUDENT
}

data class UserAccount(
    val username: String,
    val password: String,
    val role: UserRole,
    val displayName: String
)

object TestAccounts {

    val accounts = listOf(
        UserAccount(
            username = "admin",
            password = "123456",
            role = UserRole.ADMIN,
            displayName = "الإدارة"
        )
    )

    fun login(
        username: String,
        password: String
    ): UserAccount? {
        return accounts.find {
            it.username == username.trim() &&
            it.password == password
        }
    }
}
