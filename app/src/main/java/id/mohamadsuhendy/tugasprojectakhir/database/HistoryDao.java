package id.mohamadsuhendy.tugasprojectakhir.database;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

@Dao
public interface HistoryDao {

    @Insert
    void insert(TranslationHistory history);

    @Query("SELECT * FROM translation_history ORDER BY timestamp DESC")
    List<TranslationHistory> getAllHistory();

    @Delete
    void delete(TranslationHistory history);

    @Query("DELETE FROM translation_history")
    void deleteAll();
}
