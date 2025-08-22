package com.example.trackresi;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import okhttp3.*;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.IOException;

public class MainActivity extends AppCompatActivity {

    // Komponen UI
    private EditText editResi, editKurir;
    private Button btnCek;
    private TextView txtHasil;
    private CardView cardInfo;

    // API Key (didapat dari binderbyte.com)
    private final String API_KEY = "d29ec07d9be03a6fc2033a83ae2c8bf8f9ba9d6ac7264b8bec3ea45c65b9ddec";

    // HTTP client
    private final OkHttpClient client = new OkHttpClient();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.home_main);

        // Inisialisasi UI
        initializeViews();

        // Setup click listener
        setupClickListener();
    }

    private void initializeViews() {
        editResi = findViewById(R.id.editResi);
        editKurir = findViewById(R.id.editKurir);
        btnCek = findViewById(R.id.btncek);
        txtHasil = findViewById(R.id.txtHasil);
        cardInfo = findViewById(R.id.cardInfo);
    }

    private void setupClickListener() {
        btnCek.setOnClickListener(v -> {
            String resi = editResi.getText().toString().trim();
            String kurir = editKurir.getText().toString().trim();

            if (!resi.isEmpty() && !kurir.isEmpty()) {
                // Tampilkan card info saat mulai tracking
                cardInfo.setVisibility(View.VISIBLE);
                txtHasil.setText("🔄 Sedang melacak paket...\nMohon tunggu sebentar...");

                // Panggil fungsi cek resi
                cekResi(resi, kurir);
            } else {
                Toast.makeText(this, "⚠️ Mohon isi nomor resi dan ekspedisi!",
                        Toast.LENGTH_SHORT).show();
            }
        });
    }

    // Fungsi untuk memanggil API dan parsing hasil
    private void cekResi(String resi, String kurir) {
        String url = "https://api.binderbyte.com/v1/track?api_key=" + API_KEY +
                "&courier=" + kurir + "&awb=" + resi;

        Log.d("TRACK_RESI", "🔗 URL: " + url);

        Request request = new Request.Builder().url(url).build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                runOnUiThread(() -> {
                    txtHasil.setText("❌ GAGAL KONEKSI\n\n" +
                            "Terjadi kesalahan jaringan:\n" + e.getMessage() + "\n\n" +
                            "💡 Pastikan koneksi internet stabil dan coba lagi.");
                });
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                String result = response.body() != null ? response.body().string() : "";

                Log.d("TRACK_RESI", "📋 RESPONSE: " + result);

                if (result.trim().isEmpty()) {
                    runOnUiThread(() -> {
                        txtHasil.setText("⚠️ RESPON KOSONG\n\n" +
                                "Server tidak memberikan respon.\n" +
                                "Silakan coba beberapa saat lagi.");
                    });
                    return;
                }

                parseAndDisplayResult(result);
            }
        });
    }

    private void parseAndDisplayResult(String result) {
        try {
            JSONObject json = new JSONObject(result);
            int status = json.optInt("status", 0);
            String message = json.optString("message");

            if (status == 200) {
                // Parsing data berhasil
                displaySuccessResult(json);
            } else {
                // Tampilkan error dari API
                runOnUiThread(() -> {
                    txtHasil.setText("❌ TRACKING GAGAL\n\n" +
                            "Status: " + status + "\n" +
                            "Pesan: " + message + "\n\n" +
                            "💡 Pastikan:\n" +
                            "• Nomor resi benar dan aktif\n" +
                            "• Kode ekspedisi sesuai (jne, jnt, sicepat, dll)\n" +
                            "• Paket sudah di-input sistem ekspedisi");
                });
            }
        } catch (Exception e) {
            runOnUiThread(() -> {
                txtHasil.setText("❌ ERROR PARSING DATA\n\n" +
                        "Terjadi kesalahan saat memproses data:\n" + e.getMessage() + "\n\n" +
                        "💡 Coba lagi atau hubungi developer jika masalah berlanjut.");
            });
            Log.e("TRACK_RESI", "❌ Parsing error: " + e.getMessage());
        }
    }

    private void displaySuccessResult(JSONObject json) {
        try {
            JSONObject data = json.getJSONObject("data");
            JSONObject summary = data.getJSONObject("summary");
            JSONObject detail = data.getJSONObject("detail");
            JSONArray historyArray = data.getJSONArray("history");

            // Build riwayat tracking
            StringBuilder historyText = new StringBuilder();
            historyText.append("📍 RIWAYAT PENGIRIMAN:\n");
            historyText.append("\n");

            for (int i = 0; i < historyArray.length(); i++) {
                JSONObject item = historyArray.getJSONObject(i);
                historyText.append("🕐 ")
                        .append(cekKosong(item.optString("date")))
                        .append("\n📝 ")
                        .append(cekKosong(item.optString("desc")))
                        .append("\n");

                if (i < historyArray.length() - 1) {
                    historyText.append("┊\n");
                }
            }

            // Gabungkan semua informasi
            String hasil = "✅ TRACKING BERHASIL\n" +
                    "▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬\n\n" +

                    "📦 INFORMASI PAKET\n" +
                    "Resi      : " + summary.optString("awb", "-") + "\n" +
                    "Ekspedisi : " + summary.optString("courier", "-").toUpperCase() + "\n" +
                    "Layanan   : " + cekKosong(summary.optString("service")) + "\n" +
                    "Status    : " + summary.optString("status", "-") + "\n" +
                    "Tanggal   : " + cekKosong(summary.optString("date")) + "\n\n" +

                    "👤 DETAIL PENGIRIMAN\n" +
                    "Pengirim  : " + cekKosong(detail.optString("shipper")) + "\n" +
                    "Penerima  : " + cekKosong(detail.optString("receiver")) + "\n" +
                    "Asal      : " + cekKosong(detail.optString("origin")) + "\n" +
                    "Tujuan    : " + cekKosong(detail.optString("destination")) + "\n\n" +

                    historyText.toString();

            runOnUiThread(() -> txtHasil.setText(hasil));

        } catch (Exception e) {
            runOnUiThread(() -> {
                txtHasil.setText("❌ ERROR DISPLAY DATA\n\n" +
                        "Kesalahan saat menampilkan hasil:\n" + e.getMessage());
            });
        }
    }

    // Fungsi bantu: jika kosong kembalikan "-"
    private String cekKosong(String teks) {
        return (teks == null || teks.trim().isEmpty()) ? "-" : teks;
    }
}