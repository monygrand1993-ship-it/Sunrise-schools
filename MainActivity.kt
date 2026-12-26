package com.sunrise.school

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions

class MainActivity : Activity() {
    private val navy = Color.rgb(9, 48, 133)
    private val blue = Color.rgb(18, 83, 205)
    private val green = Color.rgb(28, 164, 117)
    private val ink = Color.rgb(22, 43, 83)
    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private lateinit var content: LinearLayout
    private var currentName = ""
    private var currentRole = ""
    private var currentUid = ""
    private var currentClassName = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!AppConfig.isConfigured()) { showSetupRequired(); return }
        try {
            val options = FirebaseOptions.Builder()
                .setApiKey(AppConfig.FIREBASE_API_KEY)
                .setApplicationId(AppConfig.FIREBASE_APP_ID)
                .setProjectId(AppConfig.FIREBASE_PROJECT_ID)
                .setGcmSenderId(AppConfig.FIREBASE_SENDER_ID)
                .build()
            val app = FirebaseApp.initializeApp(this, options, "sunrise-main")
            auth = FirebaseAuth.getInstance(app!!)
            db = FirebaseFirestore.getInstance(app)
            if (auth.currentUser == null) showLogin() else loadProfile()
        } catch (e: Exception) { showError("تعذر تشغيل الاتصال الآمن: ${e.localizedMessage ?: "تحقق من إعدادات الربط"}") }
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun rounded(color: Int, radius: Int = 18, stroke: Int = 0): GradientDrawable =
        GradientDrawable().apply { setColor(color); cornerRadius = dp(radius).toFloat(); if (stroke != 0) setStroke(dp(1), stroke) }

    private fun text(value: String, size: Float = 16f, color: Int = ink, bold: Boolean = false): TextView =
        TextView(this).apply {
            text = value; textSize = size; setTextColor(color); gravity = Gravity.CENTER
            if (bold) setTypeface(null, Typeface.BOLD)
            textDirection = View.TEXT_DIRECTION_RTL
            setPadding(dp(5), dp(5), dp(5), dp(5))
        }

    private fun field(hintText: String, secret: Boolean = false): EditText = EditText(this).apply {
        hint = hintText; textDirection = View.TEXT_DIRECTION_RTL; textSize = 15f
        if (secret) inputType = 129
        setPadding(dp(12), dp(8), dp(12), dp(8))
    }

    private fun page(): LinearLayout {
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(Color.rgb(245, 248, 253)) }
        val scroll = ScrollView(this)
        content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(14), dp(12), dp(14), dp(22)) }
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        return root
    }

    private fun header(subtitle: String = "حيث يشرق المستقبل") {
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; background = rounded(Color.WHITE, 20); setPadding(dp(12), dp(10), dp(12), dp(10)) }
        val logo = ImageView(this).apply { setImageResource(R.drawable.school_logo); scaleType = ImageView.ScaleType.CENTER_INSIDE }
        row.addView(logo, LinearLayout.LayoutParams(dp(64), dp(64)))
        val titles = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_VERTICAL; setPadding(dp(10), 0, 0, 0) }
        titles.addView(text(AppConfig.SCHOOL_NAME, 17f, navy, true))
        titles.addView(text(subtitle, 12f, Color.DKGRAY))
        row.addView(titles, LinearLayout.LayoutParams(0, -2, 1f))
        content.addView(row)
    }

    private fun title(s: String) { val t = text(s, 19f, navy, true); t.gravity = Gravity.RIGHT or Gravity.CENTER_VERTICAL; t.setPadding(0, dp(17), 0, dp(8)); content.addView(t) }
    private fun button(label: String, action: () -> Unit) {
        val b = TextView(this).apply { text = label; textSize = 15f; gravity = Gravity.CENTER; setTextColor(Color.WHITE); setTypeface(null, Typeface.BOLD); background = rounded(blue, 14); setPadding(dp(12), dp(13), dp(12), dp(13)); setOnClickListener { action() } }
        content.addView(b, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6); bottomMargin = dp(6) })
    }
    private fun infoCard(head: String, body: String) {
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; background = rounded(Color.WHITE, 15, Color.rgb(226,233,244)); setPadding(dp(12), dp(10), dp(12), dp(10)) }
        box.addView(text(head, 16f, navy, true).apply { gravity = Gravity.RIGHT })
        box.addView(text(body, 13f, Color.DKGRAY).apply { gravity = Gravity.RIGHT })
        content.addView(box, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) })
    }

    private fun showSetupRequired() {
        setContentView(page()); header("إعداد الاتصال المركزي")
        title("باقي خطوة واحدة لتشغيل النظام")
        infoCard("لم يتم ربط قاعدة بيانات المدرسة بعد", "هذا المشروع مجهز للاتصال بـ Firebase. يجب إنشاء مشروع المدرسة وإضافة بيانات الربط في AppConfig.kt ثم بناء APK. لا تستخدم بيانات طلاب حقيقية قبل إتمام هذه الخطوة.")
        infoCard("المطلوب", "مفتاح API ومعرّف التطبيق ومعرّف المشروع ورقم المرسل من إعدادات تطبيق Android في Firebase.")
    }

    private fun showLogin() {
        setContentView(page()); header()
        title("تسجيل الدخول")
        content.addView(text("أدخل بيانات الحساب التي وفرتها لك إدارة المدرسة", 14f, Color.DKGRAY))
        val email = field("البريد الإلكتروني")
        val password = field("كلمة المرور", true)
        content.addView(email); content.addView(password)
        button("تسجيل الدخول") {
            val e = email.text.toString().trim(); val p = password.text.toString()
            if (e.isBlank() || p.isBlank()) { toast("أدخل البريد الإلكتروني وكلمة المرور"); return@button }
            auth.signInWithEmailAndPassword(e, p).addOnSuccessListener { loadProfile() }
                .addOnFailureListener { toast("تعذر تسجيل الدخول. تحقق من البيانات والإنترنت.") }
        }
        content.addView(text("للحصول على حساب، تواصل مع إدارة المدرسة.", 12f, Color.DKGRAY))
    }

    private fun loadProfile() {
        val user = auth.currentUser ?: run { showLogin(); return }
        db.collection("users").document(user.uid).get()
            .addOnSuccessListener { doc ->
                if (!doc.exists()) { auth.signOut(); showError("هذا الحساب غير مربوط بدور في المدرسة. راجع المدير."); return@addOnSuccessListener }
                currentUid = user.uid; currentName = doc.getString("name") ?: user.email.orEmpty(); currentRole = doc.getString("role") ?: ""; currentClassName = doc.getString("className") ?: ""
                when (currentRole) { "admin" -> showAdmin(); "teacher" -> showTeacher(); "parent" -> showParent(); else -> { auth.signOut(); showError("نوع الحساب غير معروف. راجع الإدارة.") } }
            }.addOnFailureListener { toast("تعذر تحميل صلاحيات الحساب. تحقق من الإنترنت.") }
    }

    private fun commonStart(roleName: String) {
        setContentView(page()); header("$roleName • $currentName")
        content.addView(text("مرحباً، $currentName", 17f, navy, true).apply { gravity = Gravity.RIGHT; setPadding(0, dp(14), 0, dp(4)) })
    }
    private fun logout() { auth.signOut(); currentName = ""; currentRole = ""; currentUid = ""; showLogin() }

    private fun showAdmin() {
        commonStart("الإدارة")
        title("لوحة المعلومات")
        db.collection("students").get().addOnSuccessListener { snap ->
            val counts = snap.size()
            content.addView(text("إجمالي الطلبة المسجلين: $counts", 22f, green, true))
        }
        button("إدارة الطلبة") { showStudents("admin") }
        button("إنشاء حساب معلم أو ولي أمر") { createAccountDialog() }
        button("إرسال إعلان") { announcementDialog() }
        button("عرض الإعلانات") { showAnnouncements() }
        button("تسجيل الخروج") { logout() }
    }

    private fun showTeacher() {
        commonStart("المعلم")
        title("خدمات المعلم")
        button("قائمة الطلبة وتسجيل الحضور والدرجات") { showStudents("teacher") }
        button("الإعلانات") { showAnnouncements() }
        button("تسجيل الخروج") { logout() }
    }

    private fun showParent() {
        commonStart("ولي الأمر")
        title("أبنائي")
        db.collection("students").whereEqualTo("parentUid", currentUid).get()
            .addOnSuccessListener { snap ->
                if (snap.isEmpty) infoCard("لا توجد ملفات مرتبطة بحسابك", "يرجى تزويد إدارة المدرسة بحساب ولي الأمر لربطه بملف الطالب.")
                snap.documents.forEach { d ->
                    val n = d.getString("name") ?: "طالب"
                    infoCard(n, "${d.getString("stage") ?: ""} • ${d.getString("className") ?: ""}\nالحضور: ${d.getString("attendanceSummary") ?: "لا توجد بيانات"}\nالنتيجة: ${d.getString("gradeSummary") ?: "لم ترصد بعد"}")
                }
            }.addOnFailureListener { toast("تعذر تحميل بيانات الأبناء") }
        button("الإعلانات") { showAnnouncements() }
        button("تسجيل الخروج") { logout() }
    }

    private fun showStudents(mode: String) {
        commonStart(if (mode == "admin") "إدارة الطلبة" else "قائمة الفصل")
        title("الطلبة")
        if (mode == "admin") button("إضافة طالب جديد +") { addStudentDialog() }
        val studentQuery = if (mode == "teacher") db.collection("students").whereEqualTo("className", currentClassName) else db.collection("students").orderBy("name")
        studentQuery.get()
            .addOnSuccessListener { snap ->
                if (snap.isEmpty) infoCard("لا توجد سجلات بعد", "أضف الطلبة من حساب الإدارة.")
                snap.documents.forEach { d ->
                    val n = d.getString("name") ?: "بدون اسم"
                    val card = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; background = rounded(Color.WHITE, 15, Color.rgb(226,233,244)); setPadding(dp(10), dp(8), dp(10), dp(8)) }
                    card.addView(text(n, 16f, navy, true).apply { gravity = Gravity.RIGHT })
                    card.addView(text("${d.getString("stage") ?: ""} • ${d.getString("className") ?: ""}", 13f, Color.DKGRAY).apply { gravity = Gravity.RIGHT })
                    if (mode == "teacher") {
                        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                        val attendance = TextView(this).apply { text = "حاضر"; setTextColor(green); setPadding(dp(12), dp(8), dp(12), dp(8)); setOnClickListener { updateStudentField(d.id, "attendanceSummary", "تم تسجيل الحضور") } }
                        val grade = TextView(this).apply { text = "إدخال نتيجة"; setTextColor(blue); setPadding(dp(12), dp(8), dp(12), dp(8)); setOnClickListener { gradeDialog(d.id) } }
                        actions.addView(attendance); actions.addView(grade); card.addView(actions)
                    }
                    if (mode == "admin") card.setOnClickListener { studentDetails(d.id, n, d.getString("stage") ?: "", d.getString("className") ?: "") }
                    content.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) })
                }
            }.addOnFailureListener { toast("تعذر تحميل الطلبة. تحقق من صلاحيات الحساب.") }
        button("رجوع للرئيسية") { if (mode == "admin") showAdmin() else showTeacher() }
    }

    private fun addStudentDialog() {
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(8), dp(20), 0) }
        val name = field("اسم الطالب"); val stage = field("المرحلة"); val cls = field("الفصل"); val parent = field("UID ولي الأمر (اختياري)")
        listOf(name, stage, cls, parent).forEach { box.addView(it) }
        AlertDialog.Builder(this).setTitle("إضافة طالب").setView(box).setNegativeButton("إلغاء", null).setPositiveButton("حفظ") { _, _ ->
            if (name.text.isBlank()) { toast("اسم الطالب مطلوب"); return@setPositiveButton }
            val data = hashMapOf<String, Any>("name" to name.text.toString().trim(), "stage" to stage.text.toString().trim(), "className" to cls.text.toString().trim(), "parentUid" to parent.text.toString().trim(), "attendanceSummary" to "لا توجد بيانات", "gradeSummary" to "لم ترصد بعد", "createdAt" to FieldValue.serverTimestamp())
            db.collection("students").add(data).addOnSuccessListener { toast("تم حفظ الطالب ومزامنته") }.addOnFailureListener { toast("فشل الحفظ: تحقق من صلاحيات الإدارة") }
        }.show()
    }

    private fun studentDetails(id: String, name: String, stage: String, cls: String) {
        AlertDialog.Builder(this).setTitle(name).setMessage("المرحلة: $stage\nالفصل: $cls")
            .setPositiveButton("حذف السجل") { _, _ -> db.collection("students").document(id).delete().addOnSuccessListener { toast("تم الحذف") }.addOnFailureListener { toast("تعذر الحذف") } }
            .setNegativeButton("إغلاق", null).show()
    }

    private fun updateStudentField(id: String, key: String, value: String) {
        db.collection("students").document(id).update(key, value).addOnSuccessListener { toast("تمت المزامنة") }.addOnFailureListener { toast("تعذر الحفظ") }
    }

    private fun gradeDialog(id: String) {
        val grade = field("النتيجة أو الدرجة")
        AlertDialog.Builder(this).setTitle("إدخال نتيجة").setView(grade).setNegativeButton("إلغاء", null).setPositiveButton("حفظ") { _, _ ->
            if (grade.text.isNotBlank()) updateStudentField(id, "gradeSummary", grade.text.toString())
        }.show()
    }

    private fun createAccountDialog() {
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(8), dp(20), 0) }
        val name = field("اسم المستخدم"); val email = field("البريد الإلكتروني"); val pass = field("كلمة مرور مؤقتة (6 أحرف على الأقل)", true); val className = field("الفصل المكلّف به المعلم (للمعلم فقط)")
        val role = Spinner(this).apply { adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, listOf("معلم" to "teacher", "ولي أمر" to "parent").map { it.first }) }
        listOf(name, email, pass, role, className).forEach { box.addView(it) }
        AlertDialog.Builder(this).setTitle("إنشاء حساب جديد").setView(box).setNegativeButton("إلغاء", null).setPositiveButton("إنشاء") { _, _ ->
            val e = email.text.toString().trim(); val p = pass.text.toString(); val n = name.text.toString().trim(); val r = if (role.selectedItemPosition == 0) "teacher" else "parent"
            if (n.isBlank() || e.isBlank() || p.length < 6) { toast("أكمل البيانات وتأكد من كلمة المرور"); return@setPositiveButton }
            createUserSafely(e, p, n, r, className.text.toString().trim())
        }.show()
    }

    private fun createUserSafely(email: String, password: String, name: String, role: String, assignedClass: String) {
        val options = FirebaseOptions.Builder().setApiKey(AppConfig.FIREBASE_API_KEY).setApplicationId(AppConfig.FIREBASE_APP_ID).setProjectId(AppConfig.FIREBASE_PROJECT_ID).setGcmSenderId(AppConfig.FIREBASE_SENDER_ID).build()
        val secondary = try { FirebaseApp.initializeApp(this, options, "sunrise-create-${System.currentTimeMillis()}") } catch (_: Exception) { null }
        if (secondary == null) { toast("تعذر بدء إنشاء الحساب"); return }
        val secondaryAuth = FirebaseAuth.getInstance(secondary)
        secondaryAuth.createUserWithEmailAndPassword(email, password).addOnSuccessListener { result ->
            val uid = result.user?.uid ?: ""
            db.collection("users").document(uid).set(mapOf("name" to name, "email" to email, "role" to role, "className" to assignedClass, "createdAt" to FieldValue.serverTimestamp()))
                .addOnSuccessListener { toast("تم إنشاء الحساب. رقم المستخدم: $uid") }
                .addOnFailureListener { toast("تم إنشاء تسجيل الدخول لكن تعذر حفظ الصلاحية. تواصل مع الدعم.") }
                .addOnCompleteListener { secondaryAuth.signOut(); secondary.delete() }
        }.addOnFailureListener { toast("تعذر إنشاء الحساب: تحقق من البريد أو أنه مستخدم سابقاً"); secondary.delete() }
    }

    private fun announcementDialog() {
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(8), dp(20), 0) }
        val head = field("عنوان الإعلان"); val body = field("نص الإعلان")
        box.addView(head); box.addView(body)
        AlertDialog.Builder(this).setTitle("إرسال إعلان للمدرسة").setView(box).setNegativeButton("إلغاء", null).setPositiveButton("نشر") { _, _ ->
            if (head.text.isNotBlank() && body.text.isNotBlank()) db.collection("announcements").add(mapOf("title" to head.text.toString(), "body" to body.text.toString(), "createdBy" to currentUid, "createdAt" to FieldValue.serverTimestamp())).addOnSuccessListener { toast("تم نشر الإعلان") }.addOnFailureListener { toast("تعذر نشر الإعلان") }
        }.show()
    }

    private fun showAnnouncements() {
        commonStart("الإعلانات")
        title("إعلانات المدرسة")
        db.collection("announcements").orderBy("createdAt", com.google.firebase.firestore.Query.Direction.DESCENDING).limit(50).get()
            .addOnSuccessListener { snap ->
                if (snap.isEmpty) infoCard("لا توجد إعلانات", "ستظهر إعلانات المدرسة هنا.")
                snap.documents.forEach { d -> infoCard(d.getString("title") ?: "إعلان", d.getString("body") ?: "") }
            }.addOnFailureListener { toast("تعذر تحميل الإعلانات") }
        button("رجوع") { when (currentRole) { "admin" -> showAdmin(); "teacher" -> showTeacher(); else -> showParent() } }
    }

    private fun showError(message: String) { setContentView(page()); header(); title("تنبيه"); content.addView(text(message, 15f, Color.RED)); button("العودة لتسجيل الدخول") { showLogin() } }
    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_LONG).show()
}
