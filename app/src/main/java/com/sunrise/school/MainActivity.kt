package com.sunrise.school

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.widget.*
import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class Teacher(
    val name: String,
    val subject: String,
    val username: String,
    val password: String
)

class MainActivity : Activity() {

    private val prefs by lazy {
        getSharedPreferences("sunrise_data", Context.MODE_PRIVATE)
    }

    private val students = mutableListOf<Student>()
    private val teachers = mutableListOf<Teacher>()

    private lateinit var root: LinearLayout

    private val blue = Color.rgb(25, 75, 130)
    private val light = Color.rgb(245, 248, 252)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        loadData()
        showLogin()
    }

    private fun setupScreen(title: String) {
        root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setPadding(24, 24, 24, 24)
        root.setBackgroundColor(light)

        val heading = TextView(this)
        heading.text = title
        heading.textSize = 25f
        heading.setTextColor(blue)
        heading.gravity = Gravity.CENTER
        heading.setPadding(8, 18, 8, 24)
        root.addView(heading)

        val scroll = ScrollView(this)
        scroll.addView(root)
        setContentView(scroll)
    }

    private fun button(text: String, action: () -> Unit) {
        val b = Button(this)
        b.text = text
        b.textSize = 16f
        root.addView(
            b,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )
        b.setOnClickListener { action() }
    }

    private fun field(hint: String): EditText {
        val e = EditText(this)
        e.hint = hint
        e.textSize = 16f
        root.addView(e)
        return e
    }

    private fun message(text: String) {
        val t = TextView(this)
        t.text = text
        t.textSize = 17f
        t.setTextColor(Color.DKGRAY)
        t.setPadding(8, 12, 8, 12)
        root.addView(t)
    }

    private fun showLogin() {
        setupScreen("مدارس صن رايز")

        message("مرحباً بك في نظام إدارة المدارس")

        val username = field("اسم المستخدم")
        val password = field("كلمة المرور")
        password.inputType = 129

        button("تسجيل الدخول") {
            val account = TestAccounts.login(
                username.text.toString(),
                password.text.toString()
            )

            val addedTeacher = teachers.find {
                it.username == username.text.toString().trim() &&
                it.password == password.text.toString()
            }

            when {
                account != null -> openDashboard(
                    account.role,
                    account.displayName,
                    account.username
                )

                addedTeacher != null -> openDashboard(
                    UserRole.TEACHER,
                    addedTeacher.name,
                    addedTeacher.username
                )

                else -> Toast.makeText(
                    this,
                    "اسم المستخدم أو كلمة المرور غير صحيحة",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

        message("حسابات الاختبار:")
        message("الإدارة: admin / 123456")
        message("المعلم: teacher / 123456")
        message("ولي الأمر: parent / 123456")
        message("الطالب: student / 123456")
    }

    private fun openDashboard(
        role: UserRole,
        name: String,
        username: String
    ) {
        when (role) {
            UserRole.ADMIN -> adminDashboard(name)
            UserRole.TEACHER -> teacherDashboard(name)
            UserRole.PARENT -> parentDashboard(name, username)
            UserRole.STUDENT -> studentDashboard(name, username)
        }
    }

    private fun adminDashboard(name: String) {
        setupScreen("لوحة الإدارة")
        message("مرحباً $name")

        button("إضافة طالب") { addStudentScreen() }
        button("عرض الطلاب") { showStudents() }
        button("إضافة معلم") { addTeacherScreen() }
        button("عرض المعلمين") { showTeachers() }
        button("تسجيل الخروج") { showLogin() }
    }

    private fun addStudentScreen() {
        setupScreen("إضافة طالب")

        val number = field("الرقم الدراسي")
        val name = field("اسم الطالب")
        val grade = field("الصف")
        val parent = field("اسم ولي الأمر")
        val phone = field("هاتف ولي الأمر")
        val parentUser = field("اسم مستخدم ولي الأمر")
        val studentUser = field("اسم مستخدم الطالب")

        button("حفظ الطالب") {
            if (name.text.isBlank() || number.text.isBlank()) {
                message("يرجى إدخال اسم الطالب والرقم الدراسي")
                return@button
            }

            students.add(
                Student(
                    id = System.currentTimeMillis().toString(),
                    studentNumber = number.text.toString(),
                    name = name.text.toString(),
                    grade = grade.text.toString(),
                    parentName = parent.text.toString(),
                    parentPhone = phone.text.toString(),
                    parentUsername = parentUser.text.toString(),
                    studentUsername = studentUser.text.toString()
                )
            )

            saveData()
            Toast.makeText(this, "تم حفظ الطالب", Toast.LENGTH_SHORT).show()
            adminDashboard("الإدارة")
        }

        button("رجوع") { adminDashboard("الإدارة") }
    }

    private fun showStudents() {
        setupScreen("قائمة الطلاب")

        if (students.isEmpty()) {
            message("لا يوجد طلاب مسجلون")
        }

        students.forEach { student ->
            message(
                "الاسم: ${student.name}\n" +
                "الرقم: ${student.studentNumber}\n" +
                "الصف: ${student.grade}\n" +
                "ولي الأمر: ${student.parentName}\n" +
                "الهاتف: ${student.parentPhone}"
            )
        }

        button("رجوع") { adminDashboard("الإدارة") }
    }

    private fun addTeacherScreen() {
        setupScreen("إضافة معلم")

        val name = field("اسم المعلم")
        val subject = field("المادة")
        val username = field("اسم المستخدم")
        val password = field("كلمة المرور")

        button("حفظ المعلم") {
            if (name.text.isBlank() ||
                username.text.isBlank() ||
                password.text.isBlank()
            ) {
                message("أكمل البيانات المطلوبة")
                return@button
            }

            teachers.add(
                Teacher(
                    name.text.toString(),
                    subject.text.toString(),
                    username.text.toString(),
                    password.text.toString()
                )
            )

            saveData()
            Toast.makeText(this, "تمت إضافة المعلم", Toast.LENGTH_SHORT).show()
            adminDashboard("الإدارة")
        }

        button("رجوع") { adminDashboard("الإدارة") }
    }

    private fun showTeachers() {
        setupScreen("قائمة المعلمين")

        if (teachers.isEmpty()) {
            message("لا يوجد معلمون")
        }

        teachers.forEach {
            message(
                "الاسم: ${it.name}\n" +
                "المادة: ${it.subject}\n" +
                "المستخدم: ${it.username}"
            )
        }

        button("رجوع") { adminDashboard("الإدارة") }
    }

    private fun teacherDashboard(name: String) {
        setupScreen("لوحة المعلم")
        message("مرحباً $name")

        button("عرض الطلاب") {
            setupScreen("طلاب المدرسة")
            students.forEach {
                message("${it.name} - ${it.grade}")
            }
            button("رجوع") { teacherDashboard(name) }
        }

        button("تسجيل الحضور") {
            attendanceScreen(name)
        }

        button("إدخال الدرجات") {
            gradesScreen(name)
        }

        button("الواجبات") {
            homeworkScreen(name)
        }

        button("الجدول الدراسي") {
            timetableScreen(name)
        }

        button("تسجيل الخروج") { showLogin() }
    }

    private fun attendanceScreen(name: String) {
        setupScreen("تسجيل الحضور")

        if (students.isEmpty()) message("لا يوجد طلاب")

        students.forEach { student ->
            val check = CheckBox(this)
            check.text = student.name
            root.addView(check)

            button("حفظ حالة ${student.name}") {
                val status = if (check.isChecked) "حاضر" else "غائب"
                prefs.edit().putString(
                    "attendance_${student.id}",
                    status
                ).apply()

                Toast.makeText(
                    this,
                    "تم تسجيل $status",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        button("رجوع") { teacherDashboard(name) }
    }

    private fun gradesScreen(name: String) {
        setupScreen("إدخال الدرجات")

        students.forEach { student ->
            message(student.name)
            val grade = field("درجة ${student.name}")

            button("حفظ الدرجة") {
                prefs.edit().putString(
                    "grade_${student.id}",
                    grade.text.toString()
                ).apply()
                Toast.makeText(this, "تم حفظ الدرجة", Toast.LENGTH_SHORT).show()
            }
        }

        button("رجوع") { teacherDashboard(name) }
    }

    private fun homeworkScreen(name: String) {
        setupScreen("الواجبات")

        val subject = field("المادة")
        val description = field("تفاصيل الواجب")

        button("حفظ الواجب") {
            prefs.edit().putString(
                "homework",
                "${subject.text}: ${description.text}"
            ).apply()

            message("تم حفظ الواجب")
        }

        button("رجوع") { teacherDashboard(name) }
    }

    private fun timetableScreen(name: String) {
        setupScreen("الجدول الدراسي")

        val day = field("اليوم")
        val subject = field("المادة")
        val time = field("الزمن")

        button("حفظ الحصة") {
            prefs.edit().putString(
                "timetable",
                "${day.text} - ${subject.text} - ${time.text}"
            ).apply()
            message("تم حفظ الحصة")
        }

        button("رجوع") { teacherDashboard(name) }
    }

    private fun parentDashboard(name: String, username: String) {
        setupScreen("حساب ولي الأمر")
        message("مرحباً $name")

        val linked = students.filter {
            it.parentUsername == username
        }

        if (linked.isEmpty()) {
            message("لا يوجد طالب مرتبط بهذا الحساب حتى الآن")
        }

        linked.forEach { student ->
            message(
                "اسم الطالب: ${student.name}\n" +
                "الصف: ${student.grade}\n" +
                "الرقم الدراسي: ${student.studentNumber}\n" +
                "الحضور: ${prefs.getString("attendance_${student.id}", "لا توجد بيانات")}\n" +
                "الدرجة: ${prefs.getString("grade_${student.id}", "لا توجد بيانات")}"
            )
        }

        message("الواجب: ${prefs.getString("homework", "لا توجد واجبات")}")
        message("الجدول: ${prefs.getString("timetable", "لا يوجد جدول")}")

        button("تسجيل الخروج") { showLogin() }
    }

    private fun studentDashboard(name: String, username: String) {
        setupScreen("حساب الطالب")
        message("مرحباً $name")

        val student = students.find {
            it.studentUsername == username
        }

        if (student == null) {
            message("لا يوجد ملف طالب مرتبط بهذا الحساب")
        } else {
            message(
                "الاسم: ${student.name}\n" +
                "الصف: ${student.grade}\n" +
                "الرقم الدراسي: ${student.studentNumber}\n" +
                "الحضور: ${prefs.getString("attendance_${student.id}", "لا توجد بيانات")}\n" +
                "الدرجة: ${prefs.getString("grade_${student.id}", "لا توجد بيانات")}"
            )
        }

        message("الواجب: ${prefs.getString("homework", "لا توجد واجبات")}")
        message("الجدول: ${prefs.getString("timetable", "لا يوجد جدول")}")

        button("تسجيل الخروج") { showLogin() }
    }

    private fun saveData() {
        val studentArray = JSONArray()

        students.forEach {
            val obj = JSONObject()
            obj.put("id", it.id)
            obj.put("number", it.studentNumber)
            obj.put("name", it.name)
            obj.put("grade", it.grade)
            obj.put("parent", it.parentName)
            obj.put("phone", it.parentPhone)
            obj.put("parentUsername", it.parentUsername)
            obj.put("studentUsername", it.studentUsername)
            studentArray.put(obj)
        }

        val teacherArray = JSONArray()

        teachers.forEach {
            val obj = JSONObject()
            obj.put("name", it.name)
            obj.put("subject", it.subject)
            obj.put("username", it.username)
            obj.put("password", it.password)
            teacherArray.put(obj)
        }

        prefs.edit()
            .putString("students", studentArray.toString())
            .putString("teachers", teacherArray.toString())
            .apply()
    }

    private fun loadData() {
        try {
            val studentArray = JSONArray(
                prefs.getString("students", "[]")
            )

            for (i in 0 until studentArray.length()) {
                val obj = studentArray.getJSONObject(i)

                students.add(
                    Student(
                        id = obj.optString("id"),
                        studentNumber = obj.optString("number"),
                        name = obj.optString("name"),
                        grade = obj.optString("grade"),
                        parentName = obj.optString("parent"),
                        parentPhone = obj.optString("phone"),
                        parentUsername = obj.optString("parentUsername"),
                        studentUsername = obj.optString("studentUsername")
                    )
                )
            }

            val teacherArray = JSONArray(
                prefs.getString("teachers", "[]")
            )

            for (i in 0 until teacherArray.length()) {
                val obj = teacherArray.getJSONObject(i)

                teachers.add(
                    Teacher(
                        obj.optString("name"),
                        obj.optString("subject"),
                        obj.optString("username"),
                        obj.optString("password")
                    )
                )
            }
        } catch (_: Exception) {
            students.clear()
            teachers.clear()
        }
    }
}
