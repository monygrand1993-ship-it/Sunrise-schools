package com.sunrise.school

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.*
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

class MainActivity : Activity() {
    private val navy = Color.rgb(13, 44, 103)
    private val blue = Color.rgb(23, 87, 198)
    private val green = Color.rgb(25, 158, 120)
    private val ink = Color.rgb(32, 48, 77)
    private val muted = Color.rgb(105, 119, 143)
    private val pageBackground = Color.rgb(244, 247, 252)
    private val prefs by lazy { getSharedPreferences("sunrise_school", MODE_PRIVATE) }
    private lateinit var database: JSONObject
    private lateinit var body: LinearLayout
    private var signedIn: JSONObject? = null
    private var driveUri: Uri? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        driveUri = prefs.getString("drive_uri", null)?.let(Uri::parse)
        try {
            val stored = prefs.getString("school_data", null)
            database = if (stored.isNullOrBlank()) initialDatabase() else JSONObject(stored)
            if (stored.isNullOrBlank()) saveDatabase()
            showLogin()
        } catch (error: JSONException) {
            showFatal("تعذر قراءة بيانات التطبيق المحلية. أعد فتح التطبيق أو أعد ضبط بياناته.")
        }
    }

    private fun initialDatabase(): JSONObject {
        val users = JSONArray()
        users.put(newUser("admin", "123456", "مدير المدرسة", "admin"))
        users.put(newUser("teacher", "123456", "المعلم التجريبي", "teacher", "الصف الأول"))
        users.put(newUser("parent", "123456", "ولي الأمر التجريبي", "parent"))
        val students = JSONArray()
        students.put(JSONObject().put("id", "SUN-001").put("name", "ليان أحمد").put("number", "SUN-001")
            .put("stage", "ابتدائي").put("className", "الصف الأول").put("parentUsername", "parent")
            .put("attendance", "غير مسجل").put("grades", JSONObject()))
        students.put(JSONObject().put("id", "SUN-002").put("name", "عمر حسن").put("number", "SUN-002")
            .put("stage", "ابتدائي").put("className", "الصف الأول").put("parentUsername", "parent")
            .put("attendance", "غير مسجل").put("grades", JSONObject()))
        return JSONObject()
            .put("schemaVersion", 1)
            .put("schoolName", "مدارس صن رايز الخاصة")
            .put("users", users)
            .put("students", students)
            .put("announcements", JSONArray())
            .put("homework", JSONArray())
            .put("schedule", JSONArray())
            .put("updatedAt", System.currentTimeMillis())
    }

    private fun newUser(username: String, password: String, name: String, role: String, className: String = ""): JSONObject {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        return JSONObject().put("username", username).put("name", name).put("role", role)
            .put("className", className).put("salt", android.util.Base64.encodeToString(salt, android.util.Base64.NO_WRAP))
            .put("passwordHash", passwordHash(password, salt))
    }

    private fun passwordHash(password: String, salt: ByteArray): String {
        val spec = PBEKeySpec(password.toCharArray(), salt, 24000, 256)
        val bytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1").generateSecret(spec).encoded
        spec.clearPassword()
        return android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
    }

    private fun verifyPassword(user: JSONObject, password: String): Boolean {
        return try {
            val salt = android.util.Base64.decode(user.getString("salt"), android.util.Base64.NO_WRAP)
            val expected = android.util.Base64.decode(user.getString("passwordHash"), android.util.Base64.NO_WRAP)
            val actual = android.util.Base64.decode(passwordHash(password, salt), android.util.Base64.NO_WRAP)
            MessageDigest.isEqual(expected, actual)
        } catch (_: Exception) {
            false
        }
    }

    private fun saveDatabase() {
        database.put("updatedAt", System.currentTimeMillis())
        prefs.edit().putString("school_data", database.toString()).apply()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun shape(color: Int, radius: Int = 18, stroke: Int = 0): GradientDrawable =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
            if (stroke != 0) setStroke(dp(1), stroke)
        }

    private fun label(value: String, size: Float = 15f, color: Int = ink, bold: Boolean = false): TextView =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            gravity = Gravity.CENTER_VERTICAL or Gravity.RIGHT
            textDirection = View.TEXT_DIRECTION_RTL
            if (bold) setTypeface(null, Typeface.BOLD)
            setPadding(dp(3), dp(4), dp(3), dp(4))
        }

    private fun input(hintText: String, secret: Boolean = false): EditText =
        EditText(this).apply {
            hint = hintText
            textSize = 15f
            textDirection = View.TEXT_DIRECTION_RTL
            setSingleLine(true)
            inputType = if (secret) InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            else InputType.TYPE_CLASS_TEXT
            setPadding(dp(13), dp(8), dp(13), dp(8))
            background = shape(Color.WHITE, 13, Color.rgb(221, 229, 240))
        }

    private fun column(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        layoutDirection = View.LAYOUT_DIRECTION_RTL
    }

    private fun row(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        layoutDirection = View.LAYOUT_DIRECTION_RTL
    }

    private fun card(parent: LinearLayout, title: String, detail: String, action: (() -> Unit)? = null) {
        val box = column().apply {
            background = shape(Color.WHITE, 18, Color.rgb(231, 236, 245))
            setPadding(dp(14), dp(10), dp(14), dp(10))
            if (action != null) setOnClickListener { action() }
        }
        box.addView(label(title, 15f, navy, true))
        if (detail.isNotBlank()) box.addView(label(detail, 12f, muted))
        parent.addView(box, LinearLayout.LayoutParams(-1, -2).apply {
            bottomMargin = dp(9)
        })
    }

    private fun actionButton(parent: LinearLayout, title: String, primary: Boolean = false, action: () -> Unit) {
        val button = TextView(this).apply {
            text = title
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(if (primary) Color.WHITE else navy)
            setTypeface(null, Typeface.BOLD)
            background = shape(if (primary) blue else Color.WHITE, 14, if (primary) 0 else Color.rgb(218, 227, 241))
            setPadding(dp(12), dp(13), dp(12), dp(13))
            setOnClickListener { action() }
        }
        parent.addView(button, LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = dp(4)
            bottomMargin = dp(5)
        })
    }

    private fun screen(title: String, subtitle: String = "حيث يشرق المستقبل") {
        val root = column().apply { setBackgroundColor(pageBackground) }
        val header = row().apply {
            background = shape(Color.WHITE, 20)
            setPadding(dp(12), dp(8), dp(12), dp(8))
        }
        val logo = ImageView(this).apply {
            setImageResource(R.drawable.school_logo)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            contentDescription = "شعار مدارس صن رايز"
        }
        header.addView(logo, LinearLayout.LayoutParams(dp(54), dp(54)))
        val titles = column().apply {
            addView(label("مدارس صن رايز الخاصة", 15f, navy, true))
            addView(label(subtitle, 11f, muted))
        }
        header.addView(titles, LinearLayout.LayoutParams(0, -2, 1f))
        root.addView(header, LinearLayout.LayoutParams(-1, -2).apply {
            setMargins(dp(12), dp(10), dp(12), dp(4))
        })

        val scroller = ScrollView(this)
        body = column().apply { setPadding(dp(14), dp(12), dp(14), dp(16)) }
        body.addView(label(title, 21f, navy, true).apply {
            setPadding(0, dp(4), 0, dp(12))
        })
        scroller.addView(body)
        root.addView(scroller, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(bottomNavigation(), LinearLayout.LayoutParams(-1, -2))
        setContentView(root)
    }

    private fun bottomNavigation(): LinearLayout {
        val nav = row().apply {
            gravity = Gravity.CENTER
            background = shape(Color.WHITE, 18)
            setPadding(dp(5), dp(4), dp(5), dp(4))
        }
        val entries = listOf(
            "الرئيسية" to { showHome() },
            "الطلبة" to { showStudents() },
            "النتائج" to { showResults() },
            "الإعدادات" to { showSettings() }
        )
        entries.forEach { (name, action) ->
            val item = TextView(this).apply {
                text = name
                textSize = 11f
                gravity = Gravity.CENTER
                setTextColor(blue)
                setPadding(dp(4), dp(11), dp(4), dp(11))
                setOnClickListener { action() }
            }
            nav.addView(item, LinearLayout.LayoutParams(0, -2, 1f))
        }
        return nav
    }

    private fun showLogin() {
        val root = column().apply {
            gravity = Gravity.CENTER_HORIZONTAL
            setBackgroundColor(pageBackground)
            setPadding(dp(22), dp(20), dp(22), dp(18))
        }
        val scroller = ScrollView(this)
        val panel = column().apply {
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(0, dp(12), 0, dp(18))
        }
        val logo = ImageView(this).apply {
            setImageResource(R.drawable.school_logo)
            scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = "شعار مدارس صن رايز"
        }
        panel.addView(logo, LinearLayout.LayoutParams(dp(180), dp(180)).apply {
            bottomMargin = dp(8)
        })
        panel.addView(label("مدارس صن رايز الخاصة", 24f, navy, true).apply {
            gravity = Gravity.CENTER
        })
        panel.addView(label("بوابة المدرسة التعليمية", 14f, green).apply {
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(18))
        })
        val username = input("اسم المستخدم")
        val password = input("كلمة المرور", true)
        panel.addView(username, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) })
        panel.addView(password, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) })
        actionButton(panel, "تسجيل الدخول", true) {
            val user = findUser(username.text.toString().trim())
            if (user != null && verifyPassword(user, password.text.toString())) {
                signedIn = user
                showHome()
            } else {
                toast("اسم المستخدم أو كلمة المرور غير صحيحة")
            }
        }
        panel.addView(label("حسابات تجريبية: admin / 123456، teacher / 123456، parent / 123456", 11f, muted).apply {
            gravity = Gravity.CENTER
            setPadding(dp(2), dp(12), dp(2), dp(6))
        })
        panel.addView(label("نسخة تجريبية — لا تدخل بيانات طلاب حقيقية", 11f, Color.rgb(165, 95, 25)).apply {
            gravity = Gravity.CENTER
        })
        scroller.addView(panel)
        root.addView(scroller, LinearLayout.LayoutParams(-1, -1))
        setContentView(root)
    }

    private fun findUser(username: String): JSONObject? {
        val users = database.optJSONArray("users") ?: JSONArray()
        for (i in 0 until users.length()) {
            val user = users.optJSONObject(i) ?: continue
            if (user.optString("username").equals(username, ignoreCase = true)) return user
        }
        return null
    }

    private fun showHome() {
        val user = signedIn ?: run { showLogin(); return }
        val role = user.optString("role", "parent")
        screen("لوحة المعلومات", "مرحباً، ${user.optString("name")}")
        val students = visibleStudents(user)
        val stats = row()
        stats.addView(statCard("الطلبة", students.length().toString(), blue), LinearLayout.LayoutParams(0, -2, 1f))
        stats.addView(statCard("الإعلانات", (database.optJSONArray("announcements")?.length() ?: 0).toString(), green),
            LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = dp(8) })
        body.addView(stats, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) })

        if (role == "parent") {
            body.addView(label("ملف الأبناء", 16f, navy, true).apply { setPadding(0, dp(8), 0, dp(6)) })
            if (students.length() == 0) card(body, "لا توجد ملفات مرتبطة", "تواصل مع إدارة المدرسة لربط حساب ولي الأمر.")
            for (i in 0 until students.length()) {
                val student = students.optJSONObject(i) ?: continue
                card(body, student.optString("name"), "${student.optString("stage")} • ${student.optString("className")} • ${student.optString("attendance", "غير مسجل")}")
            }
        } else {
            card(body, "العام الدراسي 2025 / 2026", "ملخص سريع لبيانات المدرسة")
            card(body, "إدارة الطلبة", "إضافة السجلات ومراجعة الفصول", ::showStudents)
            card(body, "الحضور والغياب", "تسجيل حضور الطلبة حسب الفصل", ::showAttendance)
            card(body, "النتائج والدرجات", "تسجيل الدرجات ومتابعة النتائج", ::showResults)
        }
        card(body, "الإعلانات", "آخر أخبار وتنبيهات المدرسة", ::showAnnouncements)
        card(body, "الجدول الدراسي", "عرض مواعيد الحصص", { showRecords("schedule", "الجدول الدراسي") })
        card(body, "الواجبات", "متابعة الواجبات والمهام", { showRecords("homework", "الواجبات") })
        if (role == "admin") {
            card(body, "إدارة الحسابات", "إنشاء حسابات المعلمين وأولياء الأمور", ::showAccounts)
        }
    }

    private fun statCard(title: String, value: String, accent: Int): LinearLayout {
        val box = column().apply {
            background = shape(Color.WHITE, 18, Color.rgb(232, 237, 246))
            setPadding(dp(12), dp(10), dp(12), dp(10))
        }
        box.addView(label(title, 12f, muted))
        box.addView(label(value, 22f, accent, true))
        return box
    }

    private fun visibleStudents(user: JSONObject): JSONArray {
        val all = database.optJSONArray("students") ?: JSONArray()
        val role = user.optString("role")
        if (role == "admin") return all
        val result = JSONArray()
        for (i in 0 until all.length()) {
            val student = all.optJSONObject(i) ?: continue
            val canSee = when (role) {
                "parent" -> student.optString("parentUsername") == user.optString("username")
                "teacher" -> user.optString("className").isBlank() ||
                    student.optString("className") == user.optString("className")
                else -> false
            }
            if (canSee) result.put(student)
        }
        return result
    }

    private fun showStudents() {
        val user = signedIn ?: run { showLogin(); return }
        screen("الطلبة", "سجلات الطلبة والفصول")
        if (user.optString("role") == "admin") actionButton(body, "+ إضافة طالب", true, ::addStudent)
        val students = visibleStudents(user)
        if (students.length() == 0) card(body, "لا توجد سجلات", "أضف الطلبة من حساب الإدارة.")
        for (i in 0 until students.length()) {
            val student = students.optJSONObject(i) ?: continue
            val details = "${student.optString("number")} • ${student.optString("stage")} • ${student.optString("className")}\nالحضور: ${student.optString("attendance", "غير مسجل")}"
            card(body, student.optString("name", "طالب"), details) {
                if (user.optString("role") == "admin") studentActions(student)
                else showGradesFor(student)
            }
        }
    }

    private fun addStudent() {
        val fields = listOf(input("اسم الطالب"), input("الرقم المدرسي"), input("المرحلة الدراسية"), input("الفصل"), input("اسم مستخدم ولي الأمر (اختياري)"))
        val form = column().apply { fields.forEach { addView(it) } }
        AlertDialog.Builder(this).setTitle("إضافة طالب")
            .setView(form)
            .setNegativeButton("إلغاء", null)
            .setPositiveButton("حفظ", null)
            .create().also { dialog ->
                dialog.setOnShowListener {
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                        val name = fields[0].text.toString().trim()
                        if (name.isBlank()) {
                            toast("اسم الطالب مطلوب")
                            return@setOnClickListener
                        }
                        val students = database.optJSONArray("students") ?: JSONArray().also { database.put("students", it) }
                        val id = fields[1].text.toString().trim().ifBlank { "SUN-${(students.length() + 1).toString().padStart(3, '0')}" }
                        students.put(JSONObject().put("id", id).put("number", id).put("name", name)
                            .put("stage", fields[2].text.toString().trim()).put("className", fields[3].text.toString().trim())
                            .put("parentUsername", fields[4].text.toString().trim()).put("attendance", "غير مسجل")
                            .put("grades", JSONObject()))
                        saveDatabase()
                        dialog.dismiss()
                        showStudents()
                    }
                }
                dialog.show()
            }
    }

    private fun studentActions(student: JSONObject) {
        val options = arrayOf("تسجيل الحضور", "إدخال نتيجة", "حذف السجل")
        AlertDialog.Builder(this).setTitle(student.optString("name"))
            .setItems(options) { _, which ->
                when (which) {
                    0 -> markAttendance(student)
                    1 -> showGradesFor(student)
                    2 -> AlertDialog.Builder(this).setMessage("حذف سجل الطالب؟")
                        .setNegativeButton("إلغاء", null)
                        .setPositiveButton("حذف") { _, _ -> removeStudent(student.optString("id")) }
                        .show()
                }
            }.show()
    }

    private fun removeStudent(id: String) {
        val old = database.optJSONArray("students") ?: JSONArray()
        val next = JSONArray()
        for (i in 0 until old.length()) {
            val student = old.optJSONObject(i) ?: continue
            if (student.optString("id") != id) next.put(student)
        }
        database.put("students", next)
        saveDatabase()
        showStudents()
    }

    private fun showAttendance() {
        screen("الحضور والغياب", "سجّل الحالة اليومية للطلبة")
        val students = signedIn?.let(::visibleStudents) ?: JSONArray()
        if (students.length() == 0) card(body, "لا يوجد طلبة", "أضف سجلات من إدارة الطلبة.")
        for (i in 0 until students.length()) {
            val student = students.optJSONObject(i) ?: continue
            card(body, student.optString("name"), "${student.optString("className")} • ${student.optString("attendance", "غير مسجل")}") {
                markAttendance(student)
            }
        }
    }

    private fun markAttendance(student: JSONObject) {
        val current = student.optString("attendance")
        student.put("attendance", if (current == "حاضر") "غائب" else "حاضر")
        student.put("attendanceDate", System.currentTimeMillis())
        saveDatabase()
        showAttendance()
        toast("تم حفظ سجل الحضور على هذا الجهاز")
    }

    private fun showResults() {
        val user = signedIn ?: run { showLogin(); return }
        screen("النتائج والدرجات", "متابعة المستوى الدراسي")
        val students = visibleStudents(user)
        if (students.length() == 0) card(body, "لا توجد سجلات", "ستظهر النتائج عند ربط الطالب بحسابه.")
        for (i in 0 until students.length()) {
            val student = students.optJSONObject(i) ?: continue
            val grades = student.optJSONObject("grades") ?: JSONObject()
            val summary = (0 until grades.length()).mapNotNull { index ->
                val subject = grades.names()?.optString(index) ?: return@mapNotNull null
                "$subject: ${grades.optString(subject)}"
            }.joinToString(" • ")
            card(body, student.optString("name"), if (summary.isBlank()) "لم ترصد درجات بعد" else summary) {
                showGradesFor(student)
            }
        }
    }

    private fun showGradesFor(student: JSONObject) {
        if (signedIn?.optString("role") == "parent") {
            val grades = student.optJSONObject("grades") ?: JSONObject()
            AlertDialog.Builder(this).setTitle("نتائج ${student.optString("name")}")
                .setMessage(if (grades.length() == 0) "لم ترصد درجات بعد" else grades.toString())
                .setPositiveButton("إغلاق", null).show()
            return
        }
        val subject = input("اسم المادة")
        val grade = input("الدرجة")
        val form = column().apply {
            addView(subject)
            addView(grade)
        }
        AlertDialog.Builder(this).setTitle("إدخال نتيجة • ${student.optString("name")}")
            .setView(form).setNegativeButton("إلغاء", null).setPositiveButton("حفظ") { _, _ ->
                if (subject.text.isNotBlank() && grade.text.isNotBlank()) {
                    val grades = student.optJSONObject("grades") ?: JSONObject().also { student.put("grades", it) }
                    grades.put(subject.text.toString().trim(), grade.text.toString().trim())
                    saveDatabase()
                    toast("تم حفظ الدرجة على هذا الجهاز")
                } else toast("أدخل المادة والدرجة")
            }.show()
    }

    private fun showAnnouncements() = showRecords("announcements", "إعلانات المدرسة")

    private fun showRecords(key: String, title: String) {
        screen(title, "مدارس صن رايز الخاصة")
        val isAdmin = signedIn?.optString("role") == "admin"
        if (isAdmin) actionButton(body, "+ إضافة", true) { addRecord(key, title) }
        val records = database.optJSONArray(key) ?: JSONArray()
        if (records.length() == 0) card(body, "لا توجد عناصر بعد", "ستظهر التحديثات التي تضيفها الإدارة هنا.")
        for (i in records.length() - 1 downTo 0) {
            val item = records.optJSONObject(i) ?: continue
            card(body, item.optString("title", title), item.optString("body"))
        }
    }

    private fun addRecord(key: String, title: String) {
        val heading = input("العنوان")
        val details = input("التفاصيل")
        val form = column().apply {
            addView(heading)
            addView(details)
        }
        AlertDialog.Builder(this).setTitle("إضافة إلى $title").setView(form)
            .setNegativeButton("إلغاء", null).setPositiveButton("نشر") { _, _ ->
                if (heading.text.isNotBlank() && details.text.isNotBlank()) {
                    val records = database.optJSONArray(key) ?: JSONArray().also { database.put(key, it) }
                    records.put(JSONObject().put("title", heading.text.toString().trim())
                        .put("body", details.text.toString().trim()).put("createdAt", System.currentTimeMillis()))
                    saveDatabase()
                    showRecords(key, title)
                } else toast("أكمل العنوان والتفاصيل")
            }.show()
    }

    private fun showAccounts() {
        if (signedIn?.optString("role") != "admin") {
            toast("هذه الصفحة متاحة للإدارة فقط")
            return
        }
        screen("إدارة الحسابات", "بيانات الدخول التجريبية محفوظة محلياً")
        actionButton(body, "+ إنشاء حساب", true, ::addAccount)
        val users = database.optJSONArray("users") ?: JSONArray()
        for (i in 0 until users.length()) {
            val account = users.optJSONObject(i) ?: continue
            card(body, account.optString("name"), "${account.optString("username")} • ${roleName(account.optString("role"))}")
        }
        card(body, "تغيير كلمة مرور المدير", "غيّر كلمة المرور التجريبية قبل استخدام بيانات حقيقية.", ::changePassword)
    }

    private fun addAccount() {
        val name = input("الاسم")
        val username = input("اسم المستخدم")
        val password = input("كلمة مرور مؤقتة", true)
        val roles = arrayOf("معلم", "ولي أمر")
        val role = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, roles)
        }
        val form = column().apply {
            addView(name)
            addView(username)
            addView(password)
            addView(role)
        }
        AlertDialog.Builder(this).setTitle("إنشاء حساب").setView(form)
            .setNegativeButton("إلغاء", null).setPositiveButton("إنشاء") { _, _ ->
                val userName = username.text.toString().trim()
                val pass = password.text.toString()
                if (name.text.isBlank() || userName.isBlank() || pass.length < 6) {
                    toast("أدخل الاسم واسم المستخدم وكلمة مرور من 6 أحرف على الأقل")
                } else if (findUser(userName) != null) {
                    toast("اسم المستخدم مستخدم مسبقاً")
                } else {
                    val roleId = if (role.selectedItemPosition == 0) "teacher" else "parent"
                    val users = database.optJSONArray("users") ?: JSONArray().also { database.put("users", it) }
                    users.put(newUser(userName, pass, name.text.toString().trim(), roleId))
                    saveDatabase()
                    showAccounts()
                }
            }.show()
    }

    private fun roleName(role: String): String = when (role) {
        "admin" -> "مدير"
        "teacher" -> "معلم"
        "parent" -> "ولي أمر"
        else -> "طالب"
    }

    private fun changePassword() {
        val current = input("كلمة المرور الحالية", true)
        val next = input("كلمة المرور الجديدة (6 أحرف على الأقل)", true)
        val form = column().apply {
            addView(current)
            addView(next)
        }
        AlertDialog.Builder(this).setTitle("تغيير كلمة المرور").setView(form)
            .setNegativeButton("إلغاء", null).setPositiveButton("حفظ") { _, _ ->
                val account = signedIn ?: return@setPositiveButton
                if (!verifyPassword(account, current.text.toString())) {
                    toast("كلمة المرور الحالية غير صحيحة")
                } else if (next.text.length < 6) {
                    toast("كلمة المرور الجديدة قصيرة")
                } else {
                    val updated = newUser(account.optString("username"), next.text.toString(),
                        account.optString("name"), account.optString("role"), account.optString("className"))
                    val users = database.optJSONArray("users") ?: JSONArray()
                    for (i in 0 until users.length()) {
                        if (users.optJSONObject(i)?.optString("username") == account.optString("username")) {
                            users.put(i, updated)
                            break
                        }
                    }
                    signedIn = updated
                    saveDatabase()
                    toast("تم تغيير كلمة المرور")
                    showAccounts()
                }
            }.show()
    }

    private fun showSettings() {
        val user = signedIn ?: run { showLogin(); return }
        screen("الإعدادات", "الحساب والنسخ الاحتياطي")
        card(body, "الحساب الحالي", "${user.optString("name")} • ${roleName(user.optString("role"))}")
        card(body, "ملف قاعدة البيانات", driveUri?.lastPathSegment ?: "لم يتم اختيار ملف Google Drive")
        actionButton(body, "اختيار ملف قاعدة البيانات من Google Drive", true, ::pickDriveFile)
        actionButton(body, "حفظ / مزامنة إلى Drive", false, ::saveToDrive)
        actionButton(body, "تحميل البيانات من Drive", false, ::loadFromDrive)
        card(body, "مزامنة يدوية", "اختر الملف نفسه على كل جهاز. عند وجود تعديلات متزامنة، آخر عملية حفظ قد تستبدل التعديلات الأخرى.")
        card(body, "تنبيه الخصوصية", "هذه نسخة أولية بملف بيانات مشترك وصلاحيات التطبيق فقط. لا تخزن بيانات طلاب حقيقية أو كلمات مرور مستخدمين حقيقية قبل إعداد نظام خلفي آمن.")
        actionButton(body, "إدارة الحسابات", false) { if (user.optString("role") == "admin") showAccounts() else toast("للإدارة فقط") }
        actionButton(body, "تسجيل الخروج", false) {
            signedIn = null
            showLogin()
        }
    }

    private fun pickDriveFile() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/json"
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        startActivityForResult(intent, REQUEST_OPEN_DATABASE)
    }

    private fun createDriveFile() {
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/json"
            putExtra(Intent.EXTRA_TITLE, "sunrise-school-data.json")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        startActivityForResult(intent, REQUEST_CREATE_DATABASE)
    }

    @Deprecated("Uses the Android Storage Access Framework for Android 5 compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, resultData: Intent?) {
        super.onActivityResult(requestCode, resultCode, resultData)
        if ((requestCode != REQUEST_OPEN_DATABASE && requestCode != REQUEST_CREATE_DATABASE) ||
            resultCode != RESULT_OK || resultData?.data == null) return

        val uri = resultData.data!!
        try {
            val granted = resultData.flags and (Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            contentResolver.takePersistableUriPermission(uri, granted)
            driveUri = uri
            prefs.edit().putString("drive_uri", uri.toString()).apply()
            if (requestCode == REQUEST_CREATE_DATABASE) saveToDrive()
            else {
                toast("تم ربط ملف قاعدة البيانات")
                showSettings()
            }
        } catch (error: SecurityException) {
            toast("لم يمنح مزود الملفات صلاحية دائمة. أعد اختيار الملف.")
        }
    }

    private fun saveToDrive() {
        val uri = driveUri
        if (uri == null) {
            AlertDialog.Builder(this).setTitle("اختيار ملف Drive")
                .setMessage("اختر ملف قاعدة بيانات موجوداً أو أنشئ ملفاً جديداً في Google Drive.")
                .setNegativeButton("إلغاء", null)
                .setNeutralButton("اختيار ملف") { _, _ -> pickDriveFile() }
                .setPositiveButton("إنشاء ملف") { _, _ -> createDriveFile() }
                .show()
            return
        }
        try {
            saveDatabase()
            val output = contentResolver.openOutputStream(uri, "wt") ?: throw IOException("تعذر فتح الملف للكتابة")
            output.use { it.write(database.toString(2).toByteArray(Charsets.UTF_8)) }
            toast("تم حفظ نسخة البيانات في الملف المحدد")
            showSettings()
        } catch (error: Exception) {
            toast("فشل الحفظ إلى Drive: ${error.localizedMessage ?: "تحقق من الاتصال وصلاحيات الملف"}")
        }
    }

    private fun loadFromDrive() {
        val uri = driveUri
        if (uri == null) {
            toast("اختر ملف قاعدة البيانات أولاً")
            return
        }
        AlertDialog.Builder(this).setTitle("تحميل البيانات من Drive")
            .setMessage("سيتم استبدال البيانات الموجودة على هذا الجهاز بنسخة الملف المحدد.")
            .setNegativeButton("إلغاء", null)
            .setPositiveButton("تحميل") { _, _ ->
                try {
                    val input = contentResolver.openInputStream(uri) ?: throw IOException("تعذر فتح الملف للقراءة")
                    val text = input.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    val loaded = JSONObject(text)
                    if (loaded.optInt("schemaVersion") != 1 ||
                        loaded.optJSONArray("users") == null || loaded.optJSONArray("students") == null) {
                        throw JSONException("تنسيق قاعدة البيانات غير مدعوم")
                    }
                    database = loaded
                    saveDatabase()
                    signedIn = null
                    showLogin()
                    toast("تم تحميل البيانات. سجّل الدخول مجدداً.")
                } catch (error: Exception) {
                    toast("تعذر تحميل قاعدة البيانات: ${error.localizedMessage ?: "الملف غير صالح"}")
                }
            }.show()
    }

    private fun showFatal(message: String) {
        setContentView(column().apply {
            gravity = Gravity.CENTER
            setPadding(dp(24), dp(24), dp(24), dp(24))
            addView(label(message, 16f, Color.RED))
            actionButton(this, "إعادة المحاولة", true) { recreate() }
        })
    }

    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_LONG).show()

    companion object {
        private const val REQUEST_OPEN_DATABASE = 4101
        private const val REQUEST_CREATE_DATABASE = 4102
    }
}
