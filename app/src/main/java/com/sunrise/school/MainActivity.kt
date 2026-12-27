package com.sunrise.school

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject

class MainActivity : Activity() {

    private lateinit var root: LinearLayout
    private val prefs by lazy {
        getSharedPreferences("sunrise_data", MODE_PRIVATE)
    }

    private val students = mutableListOf<Student>()
    private val teachers = mutableListOf<TeacherRecord>()
    private val attendance = mutableMapOf<String, String>()
    private val grades = mutableMapOf<String, String>()
    private val homework = mutableListOf<String>()
    private val timetable = mutableListOf<String>()

    private var currentUser: UserAccount? = null

    private data class TeacherRecord(
        val name: String,
        val subject: String,
        val phone: String,
        val username: String,
        val password: String
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        loadData()
        showLogin()
    }

    private fun screen(title: String) {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 20, 22, 20)
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setBackgroundColor(0xFFF4F7FB.toInt())
        }

        val scroll = ScrollView(this)
        scroll.addView(root)
        setContentView(scroll)

        val heading = TextView(this).apply {
            text = title
            textSize = 25f
            gravity = Gravity.CENTER
            setTextColor(0xFF0D47A1.toInt())
            setPadding(8, 20, 8, 24)
        }
        root.addView(heading)
    }

    private fun text(value: String) {
        root.addView(TextView(this).apply {
            text = value
            textSize = 16f
            setTextColor(0xFF222222.toInt())
            setPadding(8, 12, 8, 12)
        })
    }

    private fun button(label: String, action: () -> Unit) {
        root.addView(Button(this).apply {
            text = label
            textSize = 16f
            setOnClickListener { action() }
        })
    }

    private fun field(label: String, value: String = ""): EditText {
        return EditText(this).apply {
            hint = label
            textSize = 16f
            setText(value)
            root.addView(this)
        }
    }

    private fun message(value: String) {
        Toast.makeText(this, value, Toast.LENGTH_SHORT).show()
    }

    // تسجيل الدخول

    private fun showLogin() {
        screen("مدارس صن رايز")
        text("مرحباً بك في نظام إدارة المدارس")
        text("أدخل اسم المستخدم وكلمة المرور")

        val username = field("اسم المستخدم")
        val password = field("كلمة المرور").apply {
            inputType = 129
        }

        button("تسجيل الدخول") {
            val user = TestAccounts.login(
                username.text.toString(),
                password.text.toString()
            )

            val savedTeacher = teachers.find {
                it.username == username.text.toString().trim() &&
                it.password == password.text.toString()
            }

            when {
                user != null -> {
                    currentUser = user
                    openDashboard(user.role)
                }

                savedTeacher != null -> {
                    currentUser = UserAccount(
                        savedTeacher.username,
                        savedTeacher.password,
                        UserRole.TEACHER,
                        savedTeacher.name
                    )
                    openDashboard(UserRole.TEACHER)
                }

                else -> message("بيانات الدخول غير صحيحة")
            }
        }

        text("حسابات الاختبار:")
        text("الإدارة: admin / 123456")
        text("المعلم: teacher / 123456")
        text("ولي الأمر: parent / 123456")
        text("الطالب: student / 123456")
    }

    private fun openDashboard(role: UserRole) {
        when (role) {
            UserRole.ADMIN -> adminDashboard()
            UserRole.TEACHER -> teacherDashboard()
            UserRole.PARENT -> parentDashboard()
            UserRole.STUDENT -> studentDashboard()
        }
    }

    // لوحة الإدارة

    private fun adminDashboard() {
        screen("لوحة الإدارة")
        text("مرحباً ${currentUser?.displayName ?: "بالإدارة"}")

        button("إدارة الطلاب") { studentList() }
        button("إضافة طالب") { studentForm() }
        button("إدارة المعلمين") { teacherList() }
        button("إضافة معلم") { teacherForm() }
        button("إدارة الواجبات") { homeworkScreen() }
        button("الجدول الدراسي") { timetableScreen() }
        button("تسجيل الخروج") { logout() }
    }

    // الطلاب

    private fun studentList() {
        screen("إدارة الطلاب")

        button("إضافة طالب جديد") { studentForm() }

        if (students.isEmpty()) {
            text("لا يوجد طلاب مسجلون.")
        }

        students.forEach { student ->
            text(
                "الاسم: ${student.name}\n" +
                "الرقم: ${student.studentNumber}\n" +
                "الصف: ${student.grade}\n" +
                "ولي الأمر: ${student.parentName}\n" +
                "الهاتف: ${student.parentPhone}"
            )

            button("تعديل") { studentForm(student) }

            button("حذف") {
                AlertDialog.Builder(this)
                    .setMessage("هل تريد حذف ${student.name}؟")
                    .setPositiveButton("حذف") { _, _ ->
                        students.remove(student)
                        saveData()
                        studentList()
                    }
                    .setNegativeButton("إلغاء", null)
                    .show()
            }
        }

        button("العودة") { adminDashboard() }
    }

    private fun studentForm(old: Student? = null) {
        screen(if (old == null) "إضافة طالب" else "تعديل طالب")

        val number = field("رقم الطالب", old?.studentNumber ?: "")
        val name = field("اسم الطالب", old?.name ?: "")
        val grade = field("الصف", old?.grade ?: "")
        val parent = field("اسم ولي الأمر", old?.parentName ?: "")
        val phone = field("هاتف ولي الأمر", old?.parentPhone ?: "")

        button("حفظ الطالب") {
            if (number.text.isBlank() || name.text.isBlank()) {
                message("أدخل رقم الطالب واسمه")
                return@button
            }

            val item = Student(
                id = old?.id ?: System.currentTimeMillis().toString(),
                studentNumber = number.text.toString().trim(),
                name = name.text.toString().trim(),
                grade = grade.text.toString().trim(),
                parentName = parent.text.toString().trim(),
                parentPhone = phone.text.toString().trim()
            )

            if (old == null) {
                students.add(item)
            } else {
                val index = students.indexOf(old)
                if (index >= 0) students[index] = item
            }

            saveData()
            message("تم حفظ بيانات الطالب")
            studentList()
        }

        button("رجوع") { studentList() }
    }

    // المعلمون

    private fun teacherList() {
        screen("إدارة المعلمين")

        button("إضافة معلم") { teacherForm() }

        if (teachers.isEmpty()) {
            text("لا يوجد معلمون مضافون بعد.")
        }

        teachers.forEach { teacher ->
            text(
                "الاسم: ${teacher.name}\n" +
                "المادة: ${teacher.subject}\n" +
                "الهاتف: ${teacher.phone}\n" +
                "اسم الدخول: ${teacher.username}"
            )

            button("حذف المعلم") {
                teachers.remove(teacher)
                saveData()
                teacherList()
            }
        }

        button("العودة للإدارة") { adminDashboard() }
    }

    private fun teacherForm() {
        screen("إضافة معلم")

        val name = field("اسم المعلم")
        val subject = field("المادة")
        val phone = field("رقم الهاتف")
        val username = field("اسم المستخدم")
        val password = field("كلمة المرور").apply {
            inputType = 129
        }

        button("حفظ المعلم") {
            val user = username.text.toString().trim()

            if (
                name.text.isBlank() ||
                user.isBlank() ||
                password.text.isBlank()
            ) {
                message("أكمل البيانات المطلوبة")
                return@button
            }

            if (
                TestAccounts.accounts.any { it.username == user } ||
                teachers.any { it.username == user }
            ) {
                message("اسم المستخدم مستخدم بالفعل")
                return@button
            }

            teachers.add(
                TeacherRecord(
                    name.text.toString().trim(),
                    subject.text.toString().trim(),
                    phone.text.toString().trim(),
                    user,
                    password.text.toString()
                )
            )

            saveData()
            message("تمت إضافة المعلم")
            teacherList()
        }

        button("رجوع") { teacherList() }
    }

    // لوحة المعلم

    private fun teacherDashboard() {
        screen("حساب المعلم")
        text("مرحباً ${currentUser?.displayName ?: "بالمعلم"}")

        button("عرض الطلاب") { teacherStudents() }
        button("تسجيل الحضور والغياب") { attendanceScreen() }
        button("رصد الدرجات") { gradesScreen() }
        button("عرض الواجبات") { homeworkScreen() }
        button("الجدول الدراسي") { timetableScreen() }
        button("تسجيل الخروج") { logout() }
    }

    private fun teacherStudents() {
        screen("طلاب المعلم")

        if (students.isEmpty()) text("لا يوجد طلاب بعد.")

        students.forEach {
            text("${it.name} - الصف ${it.grade}")
        }

        button("رجوع") { teacherDashboard() }
    }

    private fun attendanceScreen() {
        screen("الحضور والغياب")

        if (students.isEmpty()) text("لا يوجد طلاب مسجلون.")

        students.forEach { student ->
            text("${student.name} - ${student.grade}")

            button("حاضر") {
                attendance[student.id] = "حاضر"
                saveData()
                message("تم تسجيل الحضور")
            }

            button("غائب") {
                attendance[student.id] = "غائب"
                saveData()
                message("تم تسجيل الغياب")
            }

            text("الحالة: ${attendance[student.id] ?: "لم تسجل"}")
        }

        button("رجوع") { teacherDashboard() }
    }

    private fun gradesScreen() {
        screen("رصد الدرجات")

        students.forEach { student ->
            text(student.name)

            button("إدخال درجة") {
                val input = EditText(this).apply {
                    hint = "أدخل الدرجة"
                    inputType = 2
                }

                AlertDialog.Builder(this)
                    .setTitle("درجة ${student.name}")
                    .setView(input)
                    .setPositiveButton("حفظ") { _, _ ->
                        grades[student.id] = input.text.toString()
                        saveData()
                        message("تم حفظ الدرجة")
                        gradesScreen()
                    }
                    .setNegativeButton("إلغاء", null)
                    .show()
            }

            text("الدرجة: ${grades[student.id] ?: "لم ترصد"}")
        }

        button("رجوع") { teacherDashboard() }
    }

    // ولي الأمر

    private fun parentDashboard() {
        screen("حساب ولي الأمر")
        text("مرحباً بك في متابعة الأبناء")

        val children = students.filter {
            it.parentName.contains("ولي الأمر التجريبي", true)
        }

        if (children.isEmpty()) {
            text("لا توجد بيانات أبناء مرتبطة بهذا الحساب التجريبي بعد.")
        }

        children.forEach { child ->
            text(
                "اسم الطالب: ${child.name}\n" +
                "الصف: ${child.grade}\n" +
                "الحضور: ${attendance[child.id] ?: "غير مسجل"}\n" +
                "الدرجة: ${grades[child.id] ?: "غير مرصودة"}"
            )
        }

        button("الواجبات") { homeworkScreen() }
        button("الجدول الدراسي") { timetableScreen() }
        button("تسجيل الخروج") { logout() }
    }

    // الطالب

    private fun studentDashboard() {
        screen("حساب الطالب")
        text("مرحباً بك في حساب الطالب")

        val student = students.firstOrNull()

        if (student == null) {
            text("لا توجد بيانات طالب حالياً.")
        } else {
            text("اسم الطالب: ${student.name}")
            text("الصف: ${student.grade}")
            text("الحضور: ${attendance[student.id] ?: "غير مسجل"}")
            text("الدرجة: ${grades[student.id] ?: "غير مرصودة"}")
        }

        button("الواجبات") { homeworkScreen() }
        button("الجدول الدراسي") { timetableScreen() }
        button("تسجيل الخروج") { logout() }
    }

    // الواجبات

    private fun homeworkScreen() {
        screen("الواجبات")

        homework.forEach { text(it) }

        if (homework.isEmpty()) text("لا توجد واجبات حالياً.")

        if (currentUser?.role == UserRole.ADMIN ||
            currentUser?.role == UserRole.TEACHER
        ) {
            button("إضافة واجب") {
                val input = EditText(this).apply {
                    hint = "اكتب الواجب"
                }

                AlertDialog.Builder(this)
                    .setTitle("واجب جديد")
                    .setView(input)
                    .setPositiveButton("حفظ") { _, _ ->
                        if (input.text.isNotBlank()) {
                            homework.add(input.text.toString())
                            saveData()
                            homeworkScreen()
                        }
                    }
                    .setNegativeButton("إلغاء", null)
                    .show()
            }
        }

        button("رجوع") { backToDashboard() }
    }

    // الجدول الدراسي

    private fun timetableScreen() {
        screen("الجدول الدراسي")

        timetable.forEach { text(it) }

        if (timetable.isEmpty()) text("لم تتم إضافة الجدول بعد.")

        if (currentUser?.role == UserRole.ADMIN ||
            currentUser?.role == UserRole.TEACHER
        ) {
            button("إضافة حصة") {
                val input = EditText(this).apply {
                    hint = "اليوم - المادة - الزمن"
                }

                AlertDialog.Builder(this)
                    .setTitle("إضافة حصة")
                    .setView(input)
                    .setPositiveButton("حفظ") { _, _ ->
                        if (input.text.isNotBlank()) {
                            timetable.add(input.text.toString())
                            saveData()
                            timetableScreen()
                        }
                    }
                    .setNegativeButton("إلغاء", null)
                    .show()
            }
        }

        button("رجوع") { backToDashboard() }
    }

    private fun backToDashboard() {
        when (currentUser?.role) {
            UserRole.ADMIN -> adminDashboard()
            UserRole.TEACHER -> teacherDashboard()
            UserRole.PARENT -> parentDashboard()
            UserRole.STUDENT -> studentDashboard()
            else -> showLogin()
        }
    }

    private fun logout() {
        currentUser = null
        showLogin()
    }

    // حفظ البيانات على الهاتف

    private fun saveData() {
        val studentArray = JSONArray()

        students.forEach {
            studentArray.put(JSONObject().apply {
                put("id", it.id)
                put("number", it.studentNumber)
                put("name", it.name)
                put("grade", it.grade)
                put("parent", it.parentName)
                put("phone", it.parentPhone)
            })
        }

        val teacherArray = JSONArray()

        teachers.forEach {
            teacherArray.put(JSONObject().apply {
                put("name", it.name)
                put("subject", it.subject)
                put("phone", it.phone)
                put("username", it.username)
                put("password", it.password)
            })
        }

        prefs.edit()
            .putString("students", studentArray.toString())
            .putString("teachers", teacherArray.toString())
            .putString("attendance", JSONObject(attendance).toString())
            .putString("grades", JSONObject(grades).toString())
            .putString("homework", JSONArray(homework).toString())
            .putString("timetable", JSONArray(timetable).toString())
            .apply()
    }

    private fun loadData() {
        try {
            val studentArray = JSONArray(
                prefs.getString("students", "[]")
            )

            for (i in 0 until studentArray.length()) {
                val item = studentArray.getJSONObject(i)

                students.add(
                    Student(
                        id = item.optString("id"),
                        studentNumber = item.optString("number"),
                        name = item.optString("name"),
                        grade = item.optString("grade"),
                        parentName = item.optString("parent"),
                        parentPhone = item.optString("phone")
                    )
                )
            }

            val teacherArray = JSONArray(
                prefs.getString("teachers", "[]")
            )

            for (i in 0 until teacherArray.length()) {
                val item = teacherArray.getJSONObject(i)

                teachers.add(
                    TeacherRecord(
                        item.optString("name"),
                        item.optString("subject"),
                        item.optString("phone"),
                        item.optString("username"),
                        item.optString("password")
                    )
                )
            }

            val attendanceObject = JSONObject(
                prefs.getString("attendance", "{}")
            )
            attendanceObject.keys().forEach {
                attendance[it] = attendanceObject.optString(it)
            }

            val gradesObject = JSONObject(
                prefs.getString("grades", "{}")
            )
            gradesObject.keys().forEach {
                grades[it] = gradesObject.optString(it)
            }

            val homeworkArray = JSONArray(
                prefs.getString("homework", "[]")
            )
            for (i in 0 until homeworkArray.length()) {
                homework.add(homeworkArray.getString(i))
            }

            val timetableArray = JSONArray(
                prefs.getString("timetable", "[]")
            )
            for (i in 0 until timetableArray.length()) {
                timetable.add(timetableArray.getString(i))
            }

        } catch (e: Exception) {
            message("تعذر قراءة بعض البيانات المحفوظة")
        }
    }
}
