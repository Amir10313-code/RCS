package ir.mashhad.rescue

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.withContext
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

@Entity data class Folder(@PrimaryKey val key: Int, val year: Int, val month: Int)
@Entity data class Shift(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val year: Int, val month: Int, val day: Int, val hours: Int,
    val duty: Int = 1,
    val g1: String = "", val g2: String = "", val r1: String = "", val r2: String = "",
    val t1: String = "", val t2: String = "",
    val gc: Int = 1, val rc: Int = 1, val tc: Int = 1,
    val report: String = "", val changes: String = ""
)
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("""CREATE TABLE Shift_new (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, year INTEGER NOT NULL, month INTEGER NOT NULL, day INTEGER NOT NULL, hours INTEGER NOT NULL, duty INTEGER NOT NULL, g1 TEXT NOT NULL, g2 TEXT NOT NULL, r1 TEXT NOT NULL, r2 TEXT NOT NULL, t1 TEXT NOT NULL, t2 TEXT NOT NULL, gc INTEGER NOT NULL, rc INTEGER NOT NULL, tc INTEGER NOT NULL, report TEXT NOT NULL, changes TEXT NOT NULL)""")
        db.execSQL("""INSERT INTO Shift_new SELECT id, year, month, day, hours, 0, person, '', '', '', '', '', 1, 1, 1, report, changes || CASE WHEN changes = '' THEN '' ELSE char(10) END || 'وضعیت قبلی: ' || CASE option WHEN 0 THEN 'اصلی' WHEN 1 THEN 'انتقال' ELSE 'تعویض' END || CASE WHEN otherDate = '' THEN '' ELSE ' (تاریخ دیگر: ' || otherDate || ')' END FROM Shift""")
        db.execSQL("DROP TABLE Shift")
        db.execSQL("ALTER TABLE Shift_new RENAME TO Shift")
    }
}
@Dao interface ShiftDao {
    @Query("SELECT * FROM Folder ORDER BY `key`") fun folders(): Flow<List<Folder>>
    @Query("SELECT * FROM Shift ORDER BY year, month, day, id") fun shifts(): Flow<List<Shift>>
    @Upsert suspend fun save(f: Folder)
    @Upsert suspend fun save(s: Shift)
    @Delete suspend fun delete(s: Shift)
    @Delete suspend fun delete(f: Folder)
    @Query("DELETE FROM Shift") suspend fun deleteShifts()
    @Query("DELETE FROM Folder") suspend fun deleteFolders()
    @Query("DELETE FROM Shift WHERE year = :y AND month = :m") suspend fun clear(y: Int, m: Int)
}
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("""UPDATE Shift SET changes = changes || CASE WHEN changes = '' THEN '' ELSE char(10) END || 'کارآموز دوم: ' || t2, t2 = '', tc = 1 WHERE t2 <> ''""")
    }
}
@Database(entities = [Folder::class, Shift::class], version = 3, exportSchema = false)
abstract class Db : RoomDatabase() { abstract fun dao(): ShiftDao }

data class Profile(val first: String = "", val last: String = "", val gender: String = "", val code: String = "", val base: String = "")
fun folder(y: Int, m: Int) = Folder(y * 100 + m, y, m)

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val prefs = app.getSharedPreferences("user", Context.MODE_PRIVATE)
    private val db = Room.databaseBuilder(app, Db::class.java, "rescue.db").addMigrations(MIGRATION_1_2, MIGRATION_2_3).build()
    private val dao = db.dao()
    val folders = dao.folders().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val shifts = dao.shifts().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    var theme by mutableIntStateOf(prefs.getInt("theme", 2)); private set
    var profile by mutableStateOf(Profile(get("first"), get("last"), get("gender"), get("code"), get("base"))); private set
    private fun get(k: String) = prefs.getString(k, "") ?: ""
    fun chooseTheme(t: Int) { theme = t; prefs.edit().putInt("theme", t).apply() }
    fun saveProfile(p: Profile) {
        profile = p
        prefs.edit().putString("first", p.first).putString("last", p.last).putString("gender", p.gender)
            .putString("code", p.code).putString("base", p.base).apply()
    }
    fun addFolder(y: Int, m: Int) = viewModelScope.launch { dao.save(folder(y, m)) }
    fun save(s: Shift) = viewModelScope.launch { dao.save(folder(s.year, s.month)); dao.save(s) }
    fun delete(s: Shift) = viewModelScope.launch { dao.delete(s) }
    fun delete(f: Folder) = viewModelScope.launch { dao.clear(f.year, f.month); dao.delete(f) }

    var message by mutableStateOf("")
    var pending by mutableStateOf<Backup?>(null)

    fun export(uri: Uri) = viewModelScope.launch {
        message = runCatching {
            val json = Backup(theme, profile, dao.folders().first(), dao.shifts().first()).encode()
            withContext(Dispatchers.IO) {
                getApplication<Application>().contentResolver.openOutputStream(uri, "wt")!!.use { it.write(json.toByteArray()) }
            }
            "پشتیبان ذخیره شد"
        }.getOrDefault("ذخیره پشتیبان ناموفق بود")
    }
    fun read(uri: Uri) = viewModelScope.launch {
        runCatching {
            withContext(Dispatchers.IO) {
                Backup.decode(getApplication<Application>().contentResolver.openInputStream(uri)!!.use { it.readBytes().decodeToString() })
            }
        }.onSuccess { pending = it; message = "" }.onFailure { message = "فایل پشتیبان معتبر نیست؛ چیزی تغییر نکرد" }
    }
    fun restore(b: Backup) = viewModelScope.launch {
        message = runCatching {
            db.withTransaction {
                dao.deleteShifts(); dao.deleteFolders()
                b.folders.forEach { dao.save(it) }
                b.shifts.forEach { dao.save(folder(it.year, it.month)); dao.save(it) }
            }
            saveProfile(b.profile); chooseTheme(b.theme)
            "بازگردانی انجام شد"
        }.getOrDefault("بازگردانی ناموفق بود؛ اطلاعات قبلی باقی است")
    }
}
