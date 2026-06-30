package id.mohamadsuhendy.tugasprojectakhir;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executors;

import id.mohamadsuhendy.tugasprojectakhir.database.AppDatabase;
import id.mohamadsuhendy.tugasprojectakhir.database.TranslationHistory;
import id.mohamadsuhendy.tugasprojectakhir.utils.TTSManager;

public class HistoryActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private View emptyState;
    private HistoryAdapter adapter;
    private TTSManager ttsManager;
    private AppDatabase db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);

        ttsManager = TTSManager.getInstance(this);
        db = AppDatabase.getInstance(this);

        recyclerView = findViewById(R.id.recyclerView);
        emptyState = findViewById(R.id.emptyState);
        ImageButton btnBack = findViewById(R.id.btnBack);
        ImageButton btnClearAll = findViewById(R.id.btnClearAll);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new HistoryAdapter();
        recyclerView.setAdapter(adapter);

        btnBack.setOnClickListener(v -> finish());
        btnClearAll.setOnClickListener(v -> {
            new AlertDialog.Builder(this)
                    .setTitle("Hapus Semua Riwayat?")
                    .setMessage("Semua data riwayat terjemahan akan dihapus permanen.")
                    .setPositiveButton("Hapus", (d, w) -> clearAll())
                    .setNegativeButton("Batal", null)
                    .show();
        });

        loadHistory();
    }

    private void loadHistory() {
        Executors.newSingleThreadExecutor().execute(() -> {
            List<TranslationHistory> list = db.historyDao().getAllHistory();
            runOnUiThread(() -> {
                adapter.setData(list);
                emptyState.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
                recyclerView.setVisibility(list.isEmpty() ? View.GONE : View.VISIBLE);
            });
        });
    }

    private void clearAll() {
        Executors.newSingleThreadExecutor().execute(() -> {
            db.historyDao().deleteAll();
            runOnUiThread(() -> {
                adapter.setData(new ArrayList<>());
                emptyState.setVisibility(View.VISIBLE);
                recyclerView.setVisibility(View.GONE);
                ttsManager.speak("Semua riwayat telah dihapus.");
            });
        });
    }

    private void deleteItem(TranslationHistory item) {
        Executors.newSingleThreadExecutor().execute(() -> {
            db.historyDao().delete(item);
            runOnUiThread(this::loadHistory);
        });
    }

    // RecyclerView Adapter
    private class HistoryAdapter extends RecyclerView.Adapter<HistoryAdapter.ViewHolder> {

        private List<TranslationHistory> data = new ArrayList<>();
        private final SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy, HH:mm", new Locale("id", "ID"));

        void setData(List<TranslationHistory> newData) {
            this.data = newData;
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_history, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            TranslationHistory item = data.get(position);
            holder.tvTranslation.setText(item.translation);
            holder.tvGesture.setText("Isyarat: " + item.gestureName);
            holder.tvTimestamp.setText(sdf.format(new Date(item.timestamp)));

            holder.btnPlayTTS.setOnClickListener(v -> ttsManager.speak(item.translation));
            holder.btnDelete.setOnClickListener(v -> deleteItem(item));
        }

        @Override
        public int getItemCount() {
            return data.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvTranslation, tvGesture, tvTimestamp;
            ImageButton btnPlayTTS, btnDelete;

            ViewHolder(View itemView) {
                super(itemView);
                tvTranslation = itemView.findViewById(R.id.tvTranslation);
                tvGesture = itemView.findViewById(R.id.tvGesture);
                tvTimestamp = itemView.findViewById(R.id.tvTimestamp);
                btnPlayTTS = itemView.findViewById(R.id.btnPlayTTS);
                btnDelete = itemView.findViewById(R.id.btnDelete);
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        ttsManager.speak("Riwayat Terjemahan.");
    }
}
