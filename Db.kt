package bd.swapnotori.somiti

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.security.MessageDigest

data class Member(val id: Long, val name: String, val phone: String, val active: Boolean)
data class Entry(val id: Long, val type: String, val amount: Long, val note: String, val date: String)

class Db(context: Context) : SQLiteOpenHelper(context, "swapnotori.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE members(id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL, phone TEXT, active INTEGER NOT NULL DEFAULT 1)")
        db.execSQL("CREATE TABLE entries(id INTEGER PRIMARY KEY AUTOINCREMENT, type TEXT NOT NULL, amount INTEGER NOT NULL, note TEXT, date TEXT NOT NULL)")
        db.execSQL("CREATE TABLE settings(k TEXT PRIMARY KEY, v TEXT NOT NULL)")
        db.execSQL("CREATE TABLE users(id INTEGER PRIMARY KEY AUTOINCREMENT, username TEXT UNIQUE NOT NULL, passhash TEXT NOT NULL, role TEXT NOT NULL, active INTEGER NOT NULL DEFAULT 1)")
    }
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {}

    fun adminExists(): Boolean = readableDatabase.rawQuery("SELECT v FROM settings WHERE k='admin_hash'", null).use { it.moveToFirst() }

    fun createAdmin(password: String) {
        val v = ContentValues().apply { put("k", "admin_hash"); put("v", hash(password)) }
        writableDatabase.insertWithOnConflict("settings", null, v, SQLiteDatabase.CONFLICT_REPLACE)
    }
    fun login(username: String, password: String): Boolean {
        if (username != "swapnotori_admin") return false
        return readableDatabase.rawQuery("SELECT v FROM settings WHERE k='admin_hash'", null).use {
            it.moveToFirst() && it.getString(0) == hash(password)
        }
    }
    private fun hash(s: String): String = MessageDigest.getInstance("SHA-256")
        .digest(s.toByteArray()).joinToString("") { "%02x".format(it) }

    fun addMember(name: String, phone: String) {
        val v = ContentValues().apply { put("name", name); put("phone", phone); put("active", 1) }
        writableDatabase.insert("members", null, v)
    }
    fun members(): List<Member> {
        val out = mutableListOf<Member>()
        readableDatabase.rawQuery("SELECT id,name,phone,active FROM members ORDER BY id DESC", null).use {
            while (it.moveToNext()) out.add(Member(it.getLong(0), it.getString(1), it.getString(2) ?: "", it.getInt(3) == 1))
        }
        return out
    }
    fun addEntry(type: String, amount: Long, note: String, date: String) {
        val v = ContentValues().apply { put("type", type); put("amount", amount); put("note", note); put("date", date) }
        writableDatabase.insert("entries", null, v)
    }
    fun entries(): List<Entry> {
        val out = mutableListOf<Entry>()
        readableDatabase.rawQuery("SELECT id,type,amount,note,date FROM entries ORDER BY id DESC", null).use {
            while (it.moveToNext()) out.add(Entry(it.getLong(0), it.getString(1), it.getLong(2), it.getString(3) ?: "", it.getString(4)))
        }
        return out
    }
    fun total(type: String): Long =
        readableDatabase.rawQuery("SELECT COALESCE(SUM(amount),0) FROM entries WHERE type=?", arrayOf(type)).use {
            if (it.moveToFirst()) it.getLong(0) else 0L
        }
    fun memberCount(): Int =
        readableDatabase.rawQuery("SELECT COUNT(*) FROM members WHERE active=1", null).use { if (it.moveToFirst()) it.getInt(0) else 0 }
}
