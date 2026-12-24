package ir.mashhad.rescue

import android.app.Application
import android.content.Context
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

@Entity data class Folder(@PrimaryKey val key: Int, val year: Int, val month: Int)
@Entity data class Shift(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val year: Int, val month: Int, val day: Int, val hours: Int,
    val option: Int = 0, val otherDate: String = "",
    val report: String = "", val person: String = "", val changes: String = ""
)
@Dao interface ShiftDao {
    @Query("SELECT * FROM Folder ORDER BY `key`") fun folders(): Flow<List<Folder>>
    @Query("SELECT * FROM Shift ORDER BY year, month, day, id") fun shifts(): Flow<List<Shift>>
    @Upsert suspend fun save(f: Folder)
    @Upsert suspend fun save(s: Shift)
    @Delete suspend fun delete(s: Shift)
    @Delete suspend fun delete(f: Folder)
    @Query("DELETE FROM Shift WHERE year = :y AND month = :m") suspend fun clear(y: Int, m: Int)
}
@Database(entities = [Folder::class, Shift::class], version = 1, exportSchema = false)
abstract class Db : RoomDatabase() { abstract fun dao(): ShiftDao }

data class Profile(val first: String = "", val last: String = "", val gender: String = "", val code: String = "", val base: String = "")
fun folder(y: Int, m: Int) = Folder(y * 100 + m, y, m)

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val prefs = app.getSharedPreferences("user", Context.MODE_PRIVATE)
    private val dao = Room.databaseBuilder(app, Db::class.java, "rescue.db").build().dao()
    val folders = dao.folders()
    val shifts = dao.shifts()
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
}
