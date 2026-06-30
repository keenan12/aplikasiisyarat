package id.mohamadsuhendy.tugasprojectakhir;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import id.mohamadsuhendy.tugasprojectakhir.utils.TTSManager;

public class DictionaryActivity extends AppCompatActivity {

    private TTSManager ttsManager;
    private DictionaryAdapter adapter;
    private List<SignItem> allItems;

    static class SignItem {
        String emoji;
        String letter;
        String description;

        SignItem(String emoji, String letter, String description) {
            this.emoji = emoji;
            this.letter = letter;
            this.description = description;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dictionary);

        ttsManager = TTSManager.getInstance(this);

        ImageButton btnBack = findViewById(R.id.btnBack);
        EditText etSearch = findViewById(R.id.etSearch);
        RecyclerView recyclerView = findViewById(R.id.recyclerView);

        btnBack.setOnClickListener(v -> finish());

        allItems = buildDictionary();
        adapter = new DictionaryAdapter(allItems);
        recyclerView.setLayoutManager(new GridLayoutManager(this, 3));
        recyclerView.setAdapter(adapter);

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterItems(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void filterItems(String query) {
        List<SignItem> filtered = new ArrayList<>();
        for (SignItem item : allItems) {
            if (item.letter.toLowerCase().contains(query.toLowerCase()) ||
                    item.description.toLowerCase().contains(query.toLowerCase())) {
                filtered.add(item);
            }
        }
        adapter.setData(filtered);
    }

    private List<SignItem> buildDictionary() {
        List<SignItem> items = new ArrayList<>();

        // ASL Alphabet A-Z with hand shape descriptions
        items.add(new SignItem("✊", "A", "Kepalan tangan, jempol di samping"));
        items.add(new SignItem("🖐️", "B", "Telapak terbuka, jempol dilipat"));
        items.add(new SignItem("🤏", "C", "Tangan membentuk huruf C"));
        items.add(new SignItem("☝️", "D", "Telunjuk lurus, jari lain membentuk O"));
        items.add(new SignItem("✊", "E", "Semua jari melengkung ke telapak"));
        items.add(new SignItem("🤞", "F", "Ibu jari & telunjuk menyentuh, 3 jari lurus"));
        items.add(new SignItem("👉", "G", "Telunjuk & jempol menunjuk ke samping"));
        items.add(new SignItem("🤞", "H", "Telunjuk & jari tengah menunjuk ke samping"));
        items.add(new SignItem("🤙", "I", "Kelingking lurus ke atas"));
        items.add(new SignItem("🤙", "J", "Kelingking lurus, gerakkan huruf J"));
        items.add(new SignItem("🤞", "K", "Telunjuk & tengah lurus, jempol di antara"));
        items.add(new SignItem("👆", "L", "Telunjuk & jempol membentuk L"));
        items.add(new SignItem("✊", "M", "Tiga jari di atas jempol"));
        items.add(new SignItem("✊", "N", "Dua jari di atas jempol"));
        items.add(new SignItem("👌", "O", "Semua jari membentuk lingkaran O"));
        items.add(new SignItem("🤞", "P", "Seperti K tapi menunjuk ke bawah"));
        items.add(new SignItem("👇", "Q", "Seperti G tapi menunjuk ke bawah"));
        items.add(new SignItem("🤞", "R", "Telunjuk & tengah menyilang"));
        items.add(new SignItem("✊", "S", "Kepalan tangan, jempol di depan jari"));
        items.add(new SignItem("✊", "T", "Jempol di antara telunjuk & tengah"));
        items.add(new SignItem("🤞", "U", "Telunjuk & tengah lurus sejajar"));
        items.add(new SignItem("🤞", "V", "Telunjuk & tengah membentuk V"));
        items.add(new SignItem("🤟", "W", "Tiga jari (telunjuk, tengah, manis) lurus"));
        items.add(new SignItem("🤞", "X", "Telunjuk melengkung seperti kait"));
        items.add(new SignItem("🤟", "Y", "Jempol & kelingking lurus"));
        items.add(new SignItem("☝️", "Z", "Telunjuk lurus, gambar Z di udara"));

        // Numbers 0-9
        items.add(new SignItem("👌", "0", "Jari membentuk lingkaran O"));
        items.add(new SignItem("☝️", "1", "Telunjuk lurus ke atas"));
        items.add(new SignItem("✌️", "2", "Telunjuk & tengah lurus (V)"));
        items.add(new SignItem("🤟", "3", "Jempol, telunjuk, & tengah lurus"));
        items.add(new SignItem("🖐️", "4", "Empat jari lurus, jempol dilipat"));
        items.add(new SignItem("🖐️", "5", "Semua 5 jari terbuka"));
        items.add(new SignItem("🤙", "6", "Jempol & kelingking terbuka, 3 jari dilipat"));
        items.add(new SignItem("🤞", "7", "Jempol, telunjuk, & tengah menyebar"));
        items.add(new SignItem("🤞", "8", "Jempol & tengah menyentuh"));
        items.add(new SignItem("🤏", "9", "Telunjuk melengkung ke bawah"));

        // Common Gestures (detected by MediaPipe)
        items.add(new SignItem("👍", "Thumb Up", "Jempol ke atas = Bagus!"));
        items.add(new SignItem("👎", "Thumb Down", "Jempol ke bawah = Tidak Bagus"));
        items.add(new SignItem("✋", "Open Palm", "Telapak terbuka = Halo / Berhenti"));
        items.add(new SignItem("✊", "Closed Fist", "Kepalan = Ya / Setuju"));
        items.add(new SignItem("☝️", "Pointing Up", "Tunjuk ke atas = Perhatikan"));
        items.add(new SignItem("✌️", "Victory", "Peace = Damai / Angka 2"));
        items.add(new SignItem("🤟", "I Love You", "Jempol + telunjuk + kelingking = Aku Sayang Kamu"));

        return items;
    }

    // Adapter
    private class DictionaryAdapter extends RecyclerView.Adapter<DictionaryAdapter.ViewHolder> {

        private List<SignItem> data;

        DictionaryAdapter(List<SignItem> data) {
            this.data = data;
        }

        void setData(List<SignItem> newData) {
            this.data = newData;
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_dictionary, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            SignItem item = data.get(position);
            holder.tvEmoji.setText(item.emoji);
            holder.tvLetter.setText(item.letter);
            holder.tvDescription.setText(item.description);

            holder.itemView.setOnClickListener(v -> {
                ttsManager.speak("Huruf " + item.letter + ". " + item.description);
            });
        }

        @Override
        public int getItemCount() {
            return data.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvEmoji, tvLetter, tvDescription;

            ViewHolder(View itemView) {
                super(itemView);
                tvEmoji = itemView.findViewById(R.id.tvEmoji);
                tvLetter = itemView.findViewById(R.id.tvLetter);
                tvDescription = itemView.findViewById(R.id.tvDescription);
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        ttsManager.speak("Kamus Isyarat. Ketuk huruf untuk mendengar penjelasan.");
    }
}
