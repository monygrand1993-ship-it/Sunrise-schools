package com.sunrise.school

import android.app.Activity
import android.os.Bundle
import android.content.Context
import android.graphics.Color
import android.view.Gravity
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class Teacher(
    val id: String,
    val name: String,
    val subject: String,
    val username: String,
    val password: String
)

data class AttendanceRecord(
    val studentId: String,
    val date: String,
    val status: String
)

data class GradeRecord(
    val studentId: String,
    val subject: String,
    val grade: String,
    val date: String
)

data class HomeworkRecord(
    val grade: String,
    val subject: String,
    val description: String,
    val date: String
)

class MainActivity : Activity() {

    private val prefs by lazy {
        getSharedPreferences("sunrise_data", Context.MODE_PRIVATE)
    }

    private val students = mutableListOf<Student>()
    private val teachers = mutableListOf<Teacher>()
    private val attendance = mutableListOf<AttendanceRecord>()
    private val grades = mutableListOf<GradeRecord>()
    private val homework = mutableListOf<HomeworkRecord>()

    private lateinit var root: LinearLayout

    private var currentTeacher = ""
    private var currentStudentId = ""

    private val today: String
        get() = SimpleDateFormat(
            "yyyy-MM-dd",
            Locale.getDefault()
        ).format(Date())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        loadData()
        showLogin()
    }

    private fun setupScreen(title: String) {
        root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setPadding(22, 18, 22, 24)
        root.setBackgroundColor(Color.rgb(245, 248, 252))

        val heading = TextView(this)
        heading.text = title
        heading.textSize = 25f
        heading.setTextColor(Color.rgb(25, 75, 130))
        heading.gravity = Gravity.CENTER
        heading.setPadding(8, 18, 8, 24)
        root.addView(heading)

        val scroll = ScrollView(this)
        scroll.addView(root)
        setContentView(scroll)
    }

    private fun message(value: String) {
        val text = TextView(this)
        text.text = value
        text.textSize = 16f
        text.setTextColor(Color.DKGRAY)
        text.setPadding(10, 12, 10, 12)
        root.addView(text)
    }

    private fun field(hint: String): EditText {
        val edit = EditText(this)
        edit.hint = hint
        edit.textSize = 16f
        root.addView(edit)
        return edit
    }

    private fun button(
        title: String,
        action: () -> Unit
    ) {
        val b = Button(this)
        b.text = title
        b.textSize = 15f

        root.addView(
            b,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )

        b.setOnClickListener {
            action()
        }
    }

    private fun notifyUser(text: String) {
        Toast.makeText(
            this,
            text,
            Toast.LENGTH_LONG
        ).show()
    }

    private fun showLogin() {
        setupScreen("مدارس صن رايز")

        message("مرحباً بك في نظام إدارة المدارس")

        val username = field("اسم المستخدم")
        val password = field("كلمة المرور")
        password.inputType = 129

        button("تسجيل الدخول") {
            val user = username.text.toString().trim()
            val pass = password.text.toString()

            val admin = TestAccounts.login(user, pass)

            if (admin != null) {
                adminDashboard()
                return@button
            }

            val teacher = teachers.find {
                it.username == user && it.password == pass
            }

            if (teacher != null) {
                currentTeacher = teacher.name
                teacherDashboard()
                return@button
            }

            val parent = students.find {
                it.parentUsername == user &&
                it.parentPassword == pass
            }

            if (parent != null) {
                parentDashboard(user)
                return@button
            }

            val student = students.find {
                it.studentUsername == user &&
                it.studentPassword == pass
            }

            if (student != null) {
                currentStudentId = student.id
                studentDashboard()
                return@button
            }

            notifyUser("بيانات الدخول غير صحيحة")
        }

        message("حساب الإدارة التجريبي:")
        message("اسم المستخدم: admin")
        message("كلمة المرور: 123456")
    }

    // لوحة الإدارة

    private fun adminDashboard() {
        setupScreen("لوحة الإدارة")

        message("مرحباً بك في إدارة مدارس صن رايز")

        button("إضافة طالب جديد") {
            addStudentScreen()
        }

        button("قائمة الطلاب") {
            showStudents()
        }

        button("إضافة معلم جديد") {
            addTeacherScreen()
        }

        button("قائمة المعلمين") {
            showTeachers()
        }

        button("تسجيل الخروج") {
            showLogin()
        }
    }

    // إضافة الطلاب وربط الحسابات

    private fun addStudentScreen() {
        setupScreen("إضافة طالب جديد")

        val number = field("الرقم الدراسي")
        val name = field("اسم الطالب")
        val grade = field("الصف الدراسي")
        val classroom = field("الفصل")
        val subjects = field("المواد - افصل بينها بفاصلة")
        val parentName = field("اسم ولي الأمر")
        val parentPhone = field("رقم هاتف ولي الأمر")

        message("بيانات حساب ولي الأمر")
        val parentUsername = field("اسم مستخدم ولي الأمر")
        val parentPassword = field("كلمة مرور ولي الأمر")

        message("بيانات حساب الطالب")
        val studentUsername = field("اسم مستخدم الطالب")
        val studentPassword = field("كلمة مرور الطالب")

        button("حفظ الطالب والحسابات") {

            val required = listOf(
                number.text.toString(),
                name.text.toString(),
                grade.text.toString(),
                parentUsername.text.toString(),
                parentPassword.text.toString(),
                studentUsername.text.toString(),
                studentPassword.text.toString()
            )

            if (required.any { it.isBlank() }) {
                notifyUser("أكمل البيانات الأساسية والحسابات")
                return@button
            }

            val pUser = parentUsername.text.toString().trim()
            val sUser = studentUsername.text.toString().trim()

            val duplicate = students.any {
                it.parentUsername == pUser ||
                it.studentUsername == sUser ||
                it.parentUsername == sUser ||
                it.studentUsername == pUser
            } || teachers.any {
                it.username == pUser || it.username == sUser
            } || pUser == sUser || pUser == "admin" || sUser == "admin"

            if (duplicate) {
                notifyUser("اسم المستخدم مستخدم مسبقاً")
                return@button
            }

            students.add(
                Student(
                    id = System.currentTimeMillis().toString(),
                    studentNumber = number.text.toString().trim(),
                    name = name.text.toString().trim(),
                    grade = grade.text.toString().trim(),
                    classroom = classroom.text.toString().trim(),
                    subjects = subjects.text.toString().trim(),
                    parentName = parentName.text.toString().trim(),
                    parentPhone = parentPhone.text.toString().trim(),
                    parentUsername = pUser,
                    parentPassword = parentPassword.text.toString(),
                    studentUsername = sUser,
                    studentPassword = studentPassword.text.toString()
                )
            )

            saveData()

            notifyUser("تم حفظ الطالب وإنشاء الحسابين")
            adminDashboard()
        }

        button("رجوع") {
            adminDashboard()
        }
    }

    private fun showStudents() {
        setupScreen("قائمة الطلاب")

        if (students.isEmpty()) {
            message("لا يوجد طلاب مسجلون")
        }

        students.forEach { student ->
            message(
                "اسم الطالب: ${student.name}\n" +
                "الرقم الدراسي: ${student.studentNumber}\n" +
                "الصف: ${student.grade}\n" +
                "الفصل: ${student.classroom}\n" +
                "المواد: ${student.subjects}\n" +
                "ولي الأمر: ${student.parentName}\n" +
                "هاتف ولي الأمر: ${student.parentPhone}\n" +
                "حساب ولي الأمر: ${student.parentUsername}\n" +
                "حساب الطالب: ${student.studentUsername}"
            )
        }

        button("رجوع") {
            adminDashboard()
        }
    }

    // المعلمون

    private fun addTeacherScreen() {
        setupScreen("إضافة معلم")

        val name = field("اسم المعلم")
        val subject = field("المادة")
        val username = field("اسم المستخدم")
        val password = field("كلمة المرور")

        button("حفظ المعلم") {

            val user = username.text.toString().trim()

            if (
                name.text.isBlank() ||
                subject.text.isBlank() ||
                user.isBlank() ||
                password.text.isBlank()
            ) {
                notifyUser("أكمل جميع البيانات")
                return@button
            }

            val used = students.any {
                it.parentUsername == user ||
                it.studentUsername == user
            } || teachers.any {
                it.username == user
            } || user == "admin"

            if (used) {
                notifyUser("اسم المستخدم مستخدم مسبقاً")
                return@button
            }

            teachers.add(
                Teacher(
                    id = System.currentTimeMillis().toString(),
                    name = name.text.toString(),
                    subject = subject.text.toString(),
                    username = user,
                    password = password.text.toString()
                )
            )

            saveData()
            notifyUser("تمت إضافة المعلم")
            adminDashboard()
        }

        button("رجوع") {
            adminDashboard()
        }
    }

    private fun showTeachers() {
        setupScreen("قائمة المعلمين")

        if (teachers.isEmpty()) {
            message("لا يوجد معلمون")
        }

        teachers.forEach {
            message(
                "المعلم: ${it.name}\n" +
                "المادة: ${it.subject}\n" +
                "اسم المستخدم: ${it.username}"
            )
        }

        button("رجوع") {
            adminDashboard()
        }
    }

    // لوحة المعلم

    private fun teacherDashboard() {
        setupScreen("لوحة المعلم")

        message("مرحباً أستاذ $currentTeacher")

        button("عرض الطلاب") {
            teacherStudents()
        }

        button("تسجيل الحضور والغياب") {
            attendanceScreen()
        }

        button("إدخال درجات الطلاب") {
            gradesScreen()
        }

        button("إضافة واجب") {
            homeworkScreen()
        }

        button("عرض الواجبات") {
            showHomework()
        }

        button("تسجيل الخروج") {
            showLogin()
        }
    }

    private fun teacherStudents() {
        setupScreen("طلاب المدرسة")

        if (students.isEmpty()) {
            message("لا يوجد طلاب")
        }

        students.forEach {
            message(
                "${it.name}\n" +
                "الصف: ${it.grade}\n" +
                "الفصل: ${it.classroom}\n" +
                "المواد: ${it.subjects}"
            )
        }

        button("رجوع") {
            teacherDashboard()
        }
    }

    // الحضور والغياب

    private fun attendanceScreen() {
        setupScreen("تسجيل الحضور والغياب")

        message("التاريخ: $today")

        if (students.isEmpty()) {
            message("لا يوجد طلاب")
        }

        students.forEach { student ->

            message(
                "${student.name} - ${student.grade} - ${student.classroom}"
            )

            val choices = RadioGroup(this)
            choices.orientation = RadioGroup.HORIZONTAL

            val present = RadioButton(this)
            present.text = "حاضر"
            present.id = 1

            val absent = RadioButton(this)
            absent.text = "غائب"
            absent.id = 2

            choices.addView(present)
            choices.addView(absent)

            val previous = attendance.find {
                it.studentId == student.id &&
                it.date == today
            }

            if (previous?.status == "حاضر") {
                present.isChecked = true
            } else if (previous?.status == "غائب") {
                absent.isChecked = true
            }

            root.addView(choices)

            button("حفظ حضور ${student.name}") {
                val status = when (choices.checkedRadioButtonId) {
                    1 -> "حاضر"
                    2 -> "غائب"
                    else -> ""
                }

                if (status.isBlank()) {
                    notifyUser("اختر حاضر أو غائب")
                    return@button
                }

                attendance.removeAll {
                    it.studentId == student.id &&
                    it.date == today
                }

                attendance.add(
                    AttendanceRecord(
                        student.id,
                        today,
                        status
                    )
                )

                saveData()
                notifyUser("تم حفظ حالة ${student.name}")
            }
        }

        button("رجوع") {
            teacherDashboard()
        }
    }

    // الدرجات

    private fun gradesScreen() {
        setupScreen("إدخال الدرجات")

        if (students.isEmpty()) {
            message("لا يوجد طلاب")
        }

        students.forEach { student ->

            message(
                "${student.name} - ${student.grade}"
            )

            val subject = field("اسم المادة")
            val grade = field("الدرجة")

            button("حفظ درجة ${student.name}") {

                if (
                    subject.text.isBlank() ||
                    grade.text.isBlank()
                ) {
                    notifyUser("أدخل المادة والدرجة")
                    return@button
                }

                grades.add(
                    GradeRecord(
                        student.id,
                        subject.text.toString().trim(),
                        grade.text.toString().trim(),
                        today
                    )
                )

                saveData()
                notifyUser("تم حفظ الدرجة")
            }
        }

        button("رجوع") {
            teacherDashboard()
        }
    }

    // الواجبات

    private fun homeworkScreen() {
        setupScreen("إضافة واجب")

        val grade = field("الصف الدراسي")
        val subject = field("المادة")
        val description = field("تفاصيل الواجب")

        button("حفظ الواجب") {

            if (
                grade.text.isBlank() ||
                subject.text.isBlank() ||
                description.text.isBlank()
            ) {
                notifyUser("أكمل بيانات الواجب")
                return@button
            }

            homework.add(
                HomeworkRecord(
                    grade.text.toString().trim(),
                    subject.text.toString().trim(),
                    description.text.toString().trim(),
                    today
                )
            )

            saveData()
            notifyUser("تم حفظ الواجب")
            teacherDashboard()
        }

        button("رجوع") {
            teacherDashboard()
        }
    }

    private fun showHomework() {
        setupScreen("الواجبات")

        if (homework.isEmpty()) {
            message("لا توجد واجبات")
        }

        homework.forEach {
            message(
                "الصف: ${it.grade}\n" +
                "المادة: ${it.subject}\n" +
                "الواجب: ${it.description}\n" +
                "التاريخ: ${it.date}"
            )
        }

        button("رجوع") {
            teacherDashboard()
        }
    }

    // حساب ولي الأمر

    private fun parentDashboard(username: String) {
        setupScreen("حساب ولي الأمر")

        val children = students.filter {
            it.parentUsername == username
        }

        message("مرحباً بك في حساب ولي الأمر")

        if (children.isEmpty()) {
            message("لا يوجد طالب مرتبط بهذا الحساب")
        }

        children.forEach { student ->
            showStudentInformation(student)
        }

        button("تسجيل الخروج") {
            showLogin()
        }
    }

    // حساب الطالب

    private fun studentDashboard() {
        setupScreen("حساب الطالب")

        val student = students.find {
            it.id == currentStudentId
        }

        if (student == null) {
            message("لم يتم العثور على بيانات الطالب")
        } else {
            showStudentInformation(student)
        }

        button("تسجيل الخروج") {
            currentStudentId = ""
            showLogin()
        }
    }

    // معلومات الطالب المشتركة بين الحسابين

    private fun showStudentInformation(student: Student) {

        message(
            "بيانات الطالب\n" +
            "الاسم: ${student.name}\n" +
            "الرقم الدراسي: ${student.studentNumber}\n" +
            "الصف: ${student.grade}\n" +
            "الفصل: ${student.classroom}\n" +
            "المواد: ${student.subjects}\n" +
            "ولي الأمر: ${student.parentName}"
        )

        message("سجل الحضور والغياب")

        val records = attendance.filter {
            it.studentId == student.id
        }

        if (records.isEmpty()) {
            message("لا توجد سجلات حضور")
        } else {
            records.sortedByDescending { it.date }.forEach {
                message("${it.date}: ${it.status}")
            }
        }

        message("الدرجات")

        val studentGrades = grades.filter {
            it.studentId == student.id
        }

        if (studentGrades.isEmpty()) {
            message("لا توجد درجات مسجلة")
        } else {
            studentGrades.sortedByDescending { it.date }.forEach {
                message(
                    "المادة: ${it.subject}\n" +
                    "الدرجة: ${it.grade}\n" +
                    "التاريخ: ${it.date}"
                )
            }
        }

        message("الواجبات")

        val studentHomework = homework.filter {
            it.grade == student.grade
        }

        if (studentHomework.isEmpty()) {
            message("لا توجد واجبات لهذا الصف")
        } else {
            studentHomework.forEach {
                message(
                    "المادة: ${it.subject}\n" +
                    "الواجب: ${it.description}\n" +
                    "التاريخ: ${it.date}"
                )
            }
        }
    }

    // حفظ جميع البيانات محلياً

    private fun saveData() {

        val studentArray = JSONArray()

        students.forEach {
            val obj = JSONObject()

            obj.put("id", it.id)
            obj.put("number", it.studentNumber)
            obj.put("name", it.name)
            obj.put("grade", it.grade)
            obj.put("classroom", it.classroom)
            obj.put("subjects", it.subjects)
            obj.put("parentName", it.parentName)
            obj.put("parentPhone", it.parentPhone)
            obj.put("parentUsername", it.parentUsername)
            obj.put("parentPassword", it.parentPassword)
            obj.put("studentUsername", it.studentUsername)
            obj.put("studentPassword", it.studentPassword)

            studentArray.put(obj)
        }

        val teacherArray = JSONArray()

        teachers.forEach {
            val obj = JSONObject()

            obj.put("id", it.id)
            obj.put("name", it.name)
            obj.put("subject", it.subject)
            obj.put("username", it.username)
            obj.put("password", it.password)

            teacherArray.put(obj)
        }

        val attendanceArray = JSONArray()

        attendance.forEach {
            val obj = JSONObject()

            obj.put("studentId", it.studentId)
            obj.put("date", it.date)
            obj.put("status", it.status)

            attendanceArray.put(obj)
        }

        val gradeArray = JSONArray()

        grades.forEach {
            val obj = JSONObject()

            obj.put("studentId", it.studentId)
            obj.put("subject", it.subject)
            obj.put("grade", it.grade)
            obj.put("date", it.date)

            gradeArray.put(obj)
        }

        val homeworkArray = JSONArray()

        homework.forEach {
            val obj = JSONObject()

            obj.put("grade", it.grade)
            obj.put("subject", it.subject)
            obj.put("description", it.description)
            obj.put("date", it.date)

            homeworkArray.put(obj)
        }

        prefs.edit()
            .putString("students", studentArray.toString())
            .putString("teachers", teacherArray.toString())
            .putString("attendance", attendanceArray.toString())
            .putString("grades", gradeArray.toString())
            .putString("homework", homeworkArray.toString())
            .apply()
    }

    // استعادة البيانات عند فتح التطبيق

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
                        classroom = obj.optString("classroom"),
                        subjects = obj.optString("subjects"),
                        parentName = obj.optString("parentName"),
                        parentPhone = obj.optString("parentPhone"),
                        parentUsername = obj.optString("parentUsername"),
                        parentPassword = obj.optString("parentPassword"),
                        studentUsername = obj.optString("studentUsername"),
                        studentPassword = obj.optString("studentPassword")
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
                        obj.optString("id"),
                        obj.optString("name"),
                        obj.optString("subject"),
                        obj.optString("username"),
                        obj.optString("password")
                    )
                )
            }

            val attendanceArray = JSONArray(
                prefs.getString("attendance", "[]")
            )

            for (i in 0 until attendanceArray.length()) {
                val obj = attendanceArray.getJSONObject(i)

                attendance.add(
                    AttendanceRecord(
                        obj.optString("studentId"),
                        obj.optString("date"),
                        obj.optString("status")
                    )
                )
            }

            val gradeArray = JSONArray(
                prefs.getString("grades", "[]")
            )

            for (i in 0 until gradeArray.length()) {
                val obj = gradeArray.getJSONObject(i)

                grades.add(
                    GradeRecord(
                        obj.optString("studentId"),
                        obj.optString("subject"),
                        obj.optString("grade"),
                        obj.optString("date")
                    )
                )
            }

            val homeworkArray = JSONArray(
                prefs.getString("homework", "[]")
            )

            for (i in 0 until homeworkArray.length()) {
                val obj = homeworkArray.getJSONObject(i)

                homework.add(
                    HomeworkRecord(
                        obj.optString("grade"),
                        obj.optString("subject"),
                        obj.optString("description"),
                        obj.optString("date")
                    )
                )
            }

        } catch (e: Exception) {
            notifyUser("تعذر قراءة بعض البيانات المحفوظة")
        }
    }
}
