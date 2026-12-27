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
        UserAccount("admin", "123456", UserRole.ADMIN, "الإدارة"),
        UserAccount("teacher", "123456", UserRole.TEACHER, "المعلم"),
        UserAccount("parent", "123456", UserRole.PARENT, "ولي الأمر"),
        UserAccount("student", "123456", UserRole.STUDENT, "الطالب")
    )

    fun login(username: String, password: String): UserAccount? {
        return accounts.find {
            it.username == username.trim() &&
            it.password == password
        }
    }
}
