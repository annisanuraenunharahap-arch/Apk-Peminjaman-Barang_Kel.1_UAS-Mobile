package com.garasioutdoor.campingsewa

import android.database.Cursor
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class AdminActivity : AppCompatActivity() {

    private lateinit var dbHelper: DatabaseHelper
    private lateinit var etNamaBarang: EditText
    private lateinit var etHargaSewa: EditText
    private lateinit var btnTambahBarang: Button
    private lateinit var adminListTransaksiContainer: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_admin)

        dbHelper = DatabaseHelper(this)

        // Inisialisasi komponen UI dari layout XML
        etNamaBarang = findViewById(R.id.etNamaBarang)
        etHargaSewa = findViewById(R.id.etHargaSewa)
        btnTambahBarang = findViewById(R.id.btnTambahBarang)
        adminListTransaksiContainer = findViewById(R.id.adminListTransaksiContainer)

        // Tampilkan daftar transaksi kontrol admin saat pertama kali dibuka
        loadAllTransaksiAdmin()

        // Event Klik: Tambah Barang Baru ke Inventaris (SQLite CRUD - Create)
        btnTambahBarang.setOnClickListener {
            tambahBarangBaru()
        }
    }

    // Fungsi menyimpan alat camping baru ke database
    private fun tambahBarangBaru() {
        val namaBarang = etNamaBarang.text.toString().trim()
        val hargaStr = etHargaSewa.text.toString().trim()

        // Validasi input kosong
        if (namaBarang.isEmpty() || hargaStr.isEmpty()) {
            Toast.makeText(this, "Silakan lengkapi nama barang & harga sewa!", Toast.LENGTH_SHORT).show()
            return
        }

        val hargaSewa = hargaStr.toInt()

        // Simpan ke database SQLite tabel tb_gear
        val result = dbHelper.insertGear(namaBarang, hargaSewa)
        if (result != -1L) {
            Toast.makeText(this, "Alat camping berhasil ditambahkan!", Toast.LENGTH_SHORT).show()
            etNamaBarang.text.clear()
            etHargaSewa.text.clear()
        } else {
            Toast.makeText(this, "Gagal menambahkan barang baru.", Toast.LENGTH_SHORT).show()
        }
    }

    // Fungsi membaca semua transaksi dari SQLite dan menampilkannya secara dinamis
    private fun loadAllTransaksiAdmin() {
        adminListTransaksiContainer.removeAllViews()
        val cursor: Cursor = dbHelper.getAllRentals()

        if (cursor.moveToFirst()) {
            do {
                val id = cursor.getInt(cursor.getColumnIndexOrThrow(DatabaseHelper.KEY_RENTAL_ID))
                val namaPenyewa = cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.KEY_RENTAL_NAMA_PENYEWA))
                val noHp = cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.KEY_RENTAL_NOHP))
                val namaBarang = cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.KEY_GEAR_NAMA))
                val durasi = cursor.getInt(cursor.getColumnIndexOrThrow(DatabaseHelper.KEY_RENTAL_DURASI))
                val totalBiaya = cursor.getInt(cursor.getColumnIndexOrThrow(DatabaseHelper.KEY_RENTAL_TOTAL_BIAYA))
                val denda = cursor.getInt(cursor.getColumnIndexOrThrow(DatabaseHelper.KEY_RENTAL_DENDA))
                val status = cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.KEY_RENTAL_STATUS))

                // Menggunakan layout bawaan Android simple_list_item_2 untuk menampilkan 2 baris teks
                val itemView = layoutInflater.inflate(android.R.layout.simple_list_item_2, null)
                val text1 = itemView.findViewById<TextView>(android.R.id.text1)
                val text2 = itemView.findViewById<TextView>(android.R.id.text2)

                text1.text = "Penyewa: $namaPenyewa | HP: $noHp\nBarang: $namaBarang"
                text1.textSize = 14f
                text1.setTextColor(ContextCompat.getColor(this, android.R.color.black))

                text2.text = "Status: $status | Biaya: Rp $totalBiaya | Denda: Rp $denda"
                text2.textSize = 12f

                itemView.setPadding(16, 20, 16, 20)

                // Event Klik Item: Membuka kontrol admin untuk update status sewa atau hapus (CRUD Update & Delete)
                itemView.setOnClickListener {
                    tampilkanDialogAksiAdmin(id, namaPenyewa, status, totalBiaya)
                }

                adminListTransaksiContainer.addView(itemView)

                // Membuat garis pemisah antar transaksi
                val line = View(this)
                line.layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1)
                line.setBackgroundColor(ContextCompat.getColor(this, android.R.color.darker_gray))
                adminListTransaksiContainer.addView(line)

            } while (cursor.moveToNext())
        } else {
            val emptyTextView = TextView(this)
            emptyTextView.text = "Belum ada transaksi sewa di database."
            emptyTextView.setPadding(0, 16, 0, 0)
            adminListTransaksiContainer.addView(emptyTextView)
        }
        cursor.close()
    }

    // Dialog pilihan aksi pengembalian barang atau hapus data (Kriteria 5 - Dialog)
    private fun tampilkanDialogAksiAdmin(rentalId: Int, namaPenyewa: String, status: String, totalBiaya: Int) {
        val options = if (status == "Aktif") {
            arrayOf("Proses Pengembalian (Update Status)", "Hapus Transaksi (Delete)")
        } else {
            arrayOf("Hapus Transaksi (Delete)")
        }

        val builder = AlertDialog.Builder(this)
        builder.setTitle("Kelola Transaksi - $namaPenyewa")
        builder.setItems(options) { dialog, which ->
            if (options[which] == "Proses Pengembalian (Update Status)") {
                dialogProsesDenda(rentalId, totalBiaya)
            } else if (options[which] == "Hapus Transaksi (Delete)") {
                // Dialog konfirmasi sebelum menghapus data (SQLite CRUD - Delete)
                AlertDialog.Builder(this)
                    .setTitle("Konfirmasi Hapus")
                    .setMessage("Apakah Anda yakin ingin menghapus data sewa ini?")
                    .setPositiveButton("Ya, Hapus") { subDialog, _ ->
                        dbHelper.deleteRental(rentalId)
                        Toast.makeText(this, "Transaksi berhasil dihapus!", Toast.LENGTH_SHORT).show()
                        loadAllTransaksiAdmin()
                        subDialog.dismiss()
                    }
                    .setNegativeButton("Batal") { subDialog, _ -> subDialog.dismiss() }
                    .show()
            }
            dialog.dismiss()
        }
        builder.show()
    }

    // Dialog untuk menginput hari keterlambatan dan menghitung denda otomatis (SQLite CRUD - Update)
    private fun dialogProsesDenda(rentalId: Int, totalBiaya: Int) {
        val inputDendaEditText = EditText(this)
        inputDendaEditText.hint = "Jumlah hari terlambat (0 jika tepat waktu)"
        inputDendaEditText.inputType = android.text.InputType.TYPE_CLASS_NUMBER

        AlertDialog.Builder(this)
            .setTitle("Input Keterlambatan")
            .setView(inputDendaEditText)
            .setMessage("Masukkan jumlah hari keterlambatan pengembalian barang:")
            .setPositiveButton("Proses") { dialog, _ ->
                val hariKeterlambatanStr = inputDendaEditText.text.toString().trim()
                val hariKeterlambatan = if (hariKeterlambatanStr.isEmpty()) 0 else hariKeterlambatanStr.toInt()

                // Aturan denda toko: Rp 15.000,- per hari terlambat
                val totalDenda = hariKeterlambatan * 15000

                // Update data transaksi di SQLite menjadi status "Selesai" dan memasukkan nominal denda
                dbHelper.updateRentalStatus(rentalId, totalDenda)
                Toast.makeText(this, "Pengembalian diproses! Denda: Rp $totalDenda", Toast.LENGTH_LONG).show()

                loadAllTransaksiAdmin()
                dialog.dismiss()
            }
            .setNegativeButton("Batal") { dialog, _ -> dialog.dismiss() }
            .show()
    }
}