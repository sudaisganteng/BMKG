package com.bmkg.retrofit;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import com.bmkg.retrofit.model.Location;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.io.InputStream;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    RecyclerView rvLokasi;
    TextView tvBreadcrumb;

    // Menyimpan SEMUA data dari JSON
    List<Location> allData = new ArrayList<>();
    // Menyimpan data yang sedang ditampilkan
    List<Location> currentDisplayList = new ArrayList<>();

    LocationAdapter adapter;

    // Stack untuk menyimpan history kode (agar bisa back)
    List<String> historyCodes = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        rvLokasi = findViewById(R.id.rvLokasi);
        tvBreadcrumb = findViewById(R.id.tvBreadcrumb);

        rvLokasi.setLayoutManager(new LinearLayoutManager(this));

        // 1. Load semua data JSON satu kali
        allData = loadLocations();

        // 2. Setup Adapter
        adapter = new LocationAdapter(currentDisplayList, loc -> {
            handleSelection(loc);
        });
        rvLokasi.setAdapter(adapter);

        // 3. Tampilkan level awal (Provinsi)
        showLevel(null);
    }

    // Fungsi logika pemilihan bertingkat
    private void handleSelection(Location loc) {
        // Cek panjang karakter kode
        // Provinsi (2), Kota (5), Kec (8), Kel (13)

        if (loc.getCode().length() >= 13) {
            // Ini sudah level Kelurahan/Desa -> Buka WeatherActivity
            Intent intent = new Intent(MainActivity.this, com.bmkg.retrofit.WeatherActivity.class);
            intent.putExtra("kode_wilayah", loc.getCode());
            startActivity(intent);
        } else {
            // Masih level atasnya -> Masuk ke dalamnya (Drill down)
            historyCodes.add(loc.getCode()); // Simpan history untuk tombol back
            showLevel(loc.getCode());
        }
    }

    // Fungsi untuk memfilter list berdasarkan parent
    private void showLevel(String parentCode) {
        currentDisplayList.clear();

        if (parentCode == null) {
            tvBreadcrumb.setText("Pilih Provinsi");
            // Tampilkan hanya Provinsi (Kode 2 digit, misal '33')
            for (Location l : allData) {
                if (l.getCode().length() == 2) {
                    currentDisplayList.add(l);
                }
            }
        } else {
            // Cari nama parent untuk judul
            for(Location l : allData) {
                if(l.getCode().equals(parentCode)) {
                    tvBreadcrumb.setText("Di dalam: " + l.getName());
                    break;
                }
            }

            // Hitung jumlah titik pada parent (misal 33.74 -> 1 titik)
            int parentDots = parentCode.length() - parentCode.replace(".", "").length();

            for (Location l : allData) {
                // Syarat:
                // 1. Kode diawali dengan parentCode (misal 33.74...)
                // 2. Kode LEBIH PANJANG dari parent
                // 3. Adalah level tepat di bawahnya (jumlah titik selisih 1)

                if (l.getCode().startsWith(parentCode + ".") && l.getCode().length() > parentCode.length()) {
                    int childDots = l.getCode().length() - l.getCode().replace(".", "").length();

                    if (childDots == parentDots + 1) {
                        currentDisplayList.add(l);
                    }
                }
            }
        }

        // Refresh RecyclerView
        adapter.notifyDataSetChanged();
    }

    // Handle tombol Back Android untuk naik level
    @Override
    public void onBackPressed() {
        if (!historyCodes.isEmpty()) {
            // Hapus kode terakhir
            historyCodes.remove(historyCodes.size() - 1);

            if (historyCodes.isEmpty()) {
                showLevel(null); // Kembali ke Provinsi
            } else {
                // Kembali ke parent sebelumnya
                String previousCode = historyCodes.get(historyCodes.size() - 1);
                showLevel(previousCode);
            }
        } else {
            super.onBackPressed(); // Keluar aplikasi
        }
    }

    private List<Location> loadLocations() {
        List<Location> list = new ArrayList<>();
        try {
            // Pastikan nama file sesuai (lokasi_hirarki.json)
            InputStream is = getAssets().open("lokasi_hirarki.json");
            int size = is.available();
            byte[] buffer = new byte[size];
            is.read(buffer);
            is.close();
            String json = new String(buffer, "UTF-8");
            Gson gson = new Gson();
            Type listType = new TypeToken<List<Location>>() {}.getType();
            list = gson.fromJson(json, listType);
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Gagal load JSON", Toast.LENGTH_SHORT).show();
        }
        return list;
    }
}