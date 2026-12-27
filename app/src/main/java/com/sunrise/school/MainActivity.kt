package com.sunrise.school

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    private val students = mutableListOf<Student>()
    private lateinit var root: LinearLayout

    private val blue = 0xFF1565C0.toInt()
    private val darkBlue = 0xFF0D47A1.toInt()
    private val white = 0xFFFFFFFF.toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        showLogin()
    }

    private fun setupScreen(): LinearLayout {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 24, 24, 24)
            setBackgroundColor(0xFFF5F7FA.toInt())
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }

        val scroll = ScrollView(this)
        scroll.addView(root)
        setContentView(scroll)
        return root
    }

    private fun addTitle(text: String) {
        val title = TextView(this).apply {
            this.text = text
            textSize = 25f
            setTextColor(darkBlue)
            gravity = Gravity.CENTER
            setPadding(8, 24, 8, 24)
        }
        root.addView(title)
    }

    private fun addButton(text: String, action: () -> Unit) {
        val button = Button(this).apply {
            this.text = text
            textSize = 16f
            setTextColor(white)
            setBackgroundColor(blue)
            setOnClickListener { action() }
        }

        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        params.setMargins(0, 8, 0, 8)
        root.addView(button, params)
    }

    private fun addText(text: String, size: Float = 16f) {
        val view = TextView(this).apply {
            this.text = text
            textSize = size
            setTextColor(0xFF222222.toInt())
            setPadding(8, 10, 8, 10)
        }
        root.addView(view)
    }

    private fun showLogin() {
        setupScreen()
        addTitle("مدارس صن رايز")
        addText("مرحباً بك في نظام إدارة المدارس")

        val username = EditText(this).apply {
            hint = "اسم المستخدم"
            textSize = 16f
        }
        root.addView(username)

        val password = EditText(this).apply {
            hint = "كلمة المرور"
            textSize = 16f
            inputType = 129
        }
        root.addView(password)

        addButton("تسجيل الدخول") {
            if (
                username.text.toString().trim() == "admin" &&
                password.text.toString() == "123456"
            ) {
                showDashboard()
            } else {
                Toast.makeText(
                    this,
                    "اسم المستخدم أو كلمة المرور غير صحيحة",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun showDashboard() {
        setupScreen()
        addTitle("لوحة الإدارة")
        addText("مرحباً بك في نظام مدارس صن رايز")

        addButton("إدارة الطلاب") {
            showStudents()
        }

        addButton("إضافة طالب") {
            showStudentForm()
        }

        addButton("تسجيل الخروج") {
            showLogin()
        }
    }

    private fun showStudents() {
        setupScreen()
        addTitle("إدارة الطلاب")

        addButton("إضافة طالب جديد") {
            showStudentForm()
        }

        val search = EditText(this).apply {
            hint = "ابحث باسم الطالب أو رقمه"
            textSize = 16f
        }
        root.addView(search)

        val results = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        root.addView(results)

        fun refresh(query: String = "") {
            results.removeAllViews()

            val filtered = students.filter {
                it.name.contains(query, ignoreCase = true) ||
                it.studentNumber.contains(query, ignoreCase = true)
            }

            if (filtered.isEmpty()) {
                val empty = TextView(this).apply {
                    text = "لا توجد نتائج"
                    textSize = 17f
                    setPadding(8, 20, 8, 20)
                }
                results.addView(empty)
            }

            filtered.forEach { student ->
                val item = TextView(this).apply {
                    text = """
                        اسم الطالب: ${student.name}
                        الرقم: ${student.studentNumber}
                        الصف: ${student.grade}
                        ولي الأمر: ${student.parentName}
                        الهاتف: ${student.parentPhone}
                    """.trimIndent()
                    textSize = 16f
                    setTextColor(0xFF222222.toInt())
                    setPadding(12, 18, 12, 18)
                    setBackgroundColor(white)
                }

                results.addView(item)

                val editButton = Button(this).apply {
                    text = "تعديل بيانات الطالب"
                    setOnClickListener {
                        showStudentForm(student)
                    }
                }
                results.addView(editButton)

                val deleteButton = Button(this).apply {
                    text = "حذف الطالب"
                    setOnClickListener {
                        AlertDialog.Builder(this@MainActivity)
                            .setTitle("حذف الطالب")
                            .setMessage("هل تريد حذف ${student.name}؟")
                            .setPositiveButton("حذف") { _, _ ->
                                students.remove(student)
                                refresh(search.text.toString())
                            }
                            .setNegativeButton("إلغاء", null)
                            .show()
                    }
                }
                results.addView(deleteButton)
            }
        }

        search.addTextChangedListener(
            object : android.text.TextWatcher {
                override fun beforeTextChanged(
                    s: CharSequence?, start: Int, count: Int, after: Int
                ) {}

                override fun onTextChanged(
                    s: CharSequence?, start: Int, before: Int, count: Int
                ) {
                    refresh(s.toString())
                }

                override fun afterTextChanged(
                    s: android.text.Editable?
                ) {}
            }
        )

        refresh()

        addButton("العودة إلى لوحة الإدارة") {
            showDashboard()
        }
    }

    private fun showStudentForm(student: Student? = null) {
        setupScreen()
        addTitle(if (student == null) "إضافة طالب" else "تعديل بيانات الطالب")

        val number = createField("رقم الطالب", student?.studentNumber ?: "")
        val name = createField("اسم الطالب", student?.name ?: "")
        val grade = createField("الصف الدراسي", student?.grade ?: "")
        val parent = createField("اسم ولي الأمر", student?.parentName ?: "")
        val phone = createField("رقم هاتف ولي الأمر", student?.parentPhone ?: "")

        addButton("حفظ البيانات") {
            val studentName = name.text.toString().trim()
            val studentNumber = number.text.toString().trim()

            if (studentName.isEmpty() || studentNumber.isEmpty()) {
                Toast.makeText(
                    this,
                    "يرجى إدخال اسم الطالب ورقمه",
                    Toast.LENGTH_LONG
                ).show()
                return@addButton
            }

            val updatedStudent = Student(
                id = student?.id ?: System.currentTimeMillis().toString(),
                studentNumber = studentNumber,
                name = studentName,
                grade = grade.text.toString().trim(),
                parentName = parent.text.toString().trim(),
                parentPhone = phone.text.toString().trim()
            )

            if (student == null) {
                students.add(updatedStudent)
            } else {
                val index = students.indexOf(student)
                if (index >= 0) {
                    students[index] = updatedStudent
                }
            }

            Toast.makeText(
                this,
                "تم حفظ بيانات الطالب",
                Toast.LENGTH_SHORT
            ).show()

            showStudents()
        }

        addButton("إلغاء والعودة") {
            showStudents()
        }
    }

    private fun createField(label: String, value: String): EditText {
        val field = EditText(this).apply {
            hint = label
            textSize = 16f
            setText(value)
        }
        root.addView(field)
        return field
    }
}
