package id.mohamadsuhendy.tugasprojectakhir.database;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "translation_history")
public class TranslationHistory {

    @PrimaryKey(autoGenerate = true)
    public int id;

    public String gestureName;
    public String translation;
    public float confidence;
    public long timestamp;
}
