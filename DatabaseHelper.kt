package com.garasioutdoor.campingsewa

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class DatabaseHelper(context: Context) : SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        private const val DATABASE_NAME = "garasi_outdoor.db"
        private const val DATABASE_VERSION = 1

        // Definisi Tabel Barang Camping (tb_gear)
        const val TABLE_GEAR = "tb_gear"
        const val KEY_GEAR_ID = "id"
        const val KEY_GEAR_NAMA = "nama_barang"
        const val KEY_GEAR_HARGA = "harga_sewa"

        // Definisi Tabel Transaksi Sewa (tb_rental)
        const val TABLE_RENTAL = "tb_rental"
        const val KEY_RENTAL_ID = "id"
        const val KEY_RENTAL_NAMA_PENYEWA = "nama_penyewa"
        const val KEY_RENTAL_NOHP = "no_hp"
        const val KEY_RENTAL_GEAR_ID = "gear_id"
        const val KEY_RENTAL_DURASI = "durasi"
        const val KEY_RENTAL_TOTAL_BIAYA = "total_biaya"
        const val KEY_RENTAL_DENDA = "denda"
        const val KEY_RENTAL_STATUS = "status" // "Aktif" atau "Selesai"
    }

    override fun onCreate(db: SQLiteDatabase) {
        // Membuat tabel tb_gear
        val createGearTable = ("CREATE TABLE " + TABLE_GEAR + "("
                + KEY_GEAR_ID + " INTEGER PRIMARY KEY AUTOINCREMENT,"
                + KEY_GEAR_NAMA + " TEXT,"
                + KEY_GEAR_HARGA + " INTEGER" + ")")
        db.execSQL(createGearTable)

        // Membuat tabel tb_rental
        val createRentalTable = ("CREATE TABLE " + TABLE_RENTAL + "("
                + KEY_RENTAL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT,"
                + KEY_RENTAL_NAMA_PENYEWA + " TEXT,"
                + KEY_RENTAL_NOHP + " TEXT,"
                + KEY_RENTAL_GEAR_ID + " INTEGER,"
                + KEY_RENTAL_DURASI + " INTEGER,"
                + KEY_RENTAL_TOTAL_BIAYA + " INTEGER,"
                + KEY_RENTAL_DENDA + " INTEGER,"
                + KEY_RENTAL_STATUS + " TEXT" + ")")
        db.execSQL(createRentalTable)

        // Seeding Data Awal (Default Inventaris Toko Garasi Outdoor)
        db.execSQL("INSERT INTO $TABLE_GEAR ($KEY_GEAR_NAMA, $KEY_GEAR_HARGA) VALUES ('Tenda Dome Kapasitas 4 Orang', 45000)")
        db.execSQL("INSERT INTO $TABLE_GEAR ($KEY_GEAR_NAMA, $KEY_GEAR_HARGA) VALUES ('Tas Carrier Eiger 60L', 35000)")
        db.execSQL("INSERT INTO $TABLE_GEAR ($KEY_GEAR_NAMA, $KEY_GEAR_HARGA) VALUES ('Sleeping Bag Polar', 15000)")
        db.execSQL("INSERT INTO $TABLE_GEAR ($KEY_GEAR_NAMA, $KEY_GEAR_HARGA) VALUES ('Kompor Camping Mini &amp; Gas', 20000)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_GEAR")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_RENTAL")
        onCreate(db)
    }

    // ================== CRUD TABEL GEAR (ALAT CAMPING) ==================

    // CREATE: Fungsi Tambah Barang Baru (Dipakai di AdminActivity)
    fun insertGear(nama: String, harga: Int): Long {
        val db = this.writableDatabase
        val values = ContentValues()
        values.put(KEY_GEAR_NAMA, nama)
        values.put(KEY_GEAR_HARGA, harga)
        return db.insert(TABLE_GEAR, null, values)
    }

    // READ: Fungsi Ambil Semua Barang Camping
    fun getAllGears(): Cursor {
        val db = this.readableDatabase
        return db.rawQuery("SELECT * FROM $TABLE_GEAR", null)
    }

    // READ SINGLE: Ambil Tarif Harga Berdasarkan ID
    fun getGearPrice(gearId: Int): Int {
        val db = this.readableDatabase
        val cursor = db.rawQuery("SELECT $KEY_GEAR_HARGA FROM $TABLE_GEAR WHERE $KEY_GEAR_ID = ?", arrayOf(gearId.toString()))
        var harga = 0
        if (cursor.moveToFirst()) {
            harga = cursor.getInt(0)
        }
        cursor.close()
        return harga
    }

    // ================== CRUD TABEL RENTAL (TRANSAKSI SEWA) ==================

    // CREATE: Simpan Booking Baru (Dipakai di MainActivity)
    fun insertRental(namaPenyewa: String, noHp: String, gearId: Int, durasi: Int, totalBiaya: Int): Long {
        val db = this.writableDatabase
        val values = ContentValues()
        values.put(KEY_RENTAL_NAMA_PENYEWA, namaPenyewa)
        values.put(KEY_RENTAL_NOHP, noHp)
        values.put(KEY_RENTAL_GEAR_ID, gearId)
        values.put(KEY_RENTAL_DURASI, durasi)
        values.put(KEY_RENTAL_TOTAL_BIAYA, totalBiaya)
        values.put(KEY_RENTAL_DENDA, 0) // Default denda awal = Rp 0
        values.put(KEY_RENTAL_STATUS, "Aktif")
        return db.insert(TABLE_RENTAL, null, values)
    }

    // READ: Ambil Semua Data Transaksi (Menggunakan SQL Inner Join)
    fun getAllRentals(): Cursor {
        val db = this.readableDatabase
        val query = "SELECT r.*, g.$KEY_GEAR_NAMA, g.$KEY_GEAR_HARGA " +
                "FROM $TABLE_RENTAL r " +
                "INNER JOIN $TABLE_GEAR g ON r.$KEY_RENTAL_GEAR_ID = g.$KEY_GEAR_ID"
        return db.rawQuery(query, null)
    }

    // UPDATE: Update Status Sewa & Denda Saat Barang Kembali (AdminActivity)
    fun updateRentalStatus(rentalId: Int, denda: Int): Int {
        val db = this.writableDatabase
        val values = ContentValues()
        values.put(KEY_RENTAL_STATUS, "Selesai")
        values.put(KEY_RENTAL_DENDA, denda)
        return db.update(TABLE_RENTAL, values, "$KEY_RENTAL_ID = ?", arrayOf(rentalId.toString()))
    }

    // DELETE: Menghapus Data Transaksi (AdminActivity)
    fun deleteRental(rentalId: Int): Int {
        val db = this.writableDatabase
        return db.delete(TABLE_RENTAL, "$KEY_RENTAL_ID = ?", arrayOf(rentalId.toString()))
    }
}