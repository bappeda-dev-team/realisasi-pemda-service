ALTER TABLE IF EXISTS realisasi_target_tujuan_pemda
    ALTER COLUMN jenis_realisasi DROP NOT NULL;

ALTER TABLE IF EXISTS realisasi_target_sasaran_pemda
    ALTER COLUMN jenis_realisasi DROP NOT NULL;

ALTER TABLE IF EXISTS realisasi_target_tujuan_opd
    ALTER COLUMN jenis_realisasi DROP NOT NULL;

ALTER TABLE IF EXISTS realisasi_target_sasaran_opd
    ALTER COLUMN jenis_realisasi DROP NOT NULL;

ALTER TABLE IF EXISTS realisasi_target_renaksi_opd
    ALTER COLUMN jenis_realisasi DROP NOT NULL;

ALTER TABLE IF EXISTS realisasi_target_renja_program_opd
    ALTER COLUMN jenis_realisasi DROP NOT NULL;

ALTER TABLE IF EXISTS realisasi_target_renja_kegiatan_opd
    ALTER COLUMN jenis_realisasi DROP NOT NULL;

ALTER TABLE IF EXISTS realisasi_target_renja_subkegiatan_opd
    ALTER COLUMN jenis_realisasi DROP NOT NULL;

ALTER TABLE IF EXISTS realisasi_target_rekin_individu
    ALTER COLUMN jenis_realisasi DROP NOT NULL;

ALTER TABLE IF EXISTS realisasi_target_renaksi_individu
    ALTER COLUMN jenis_realisasi DROP NOT NULL;

ALTER TABLE IF EXISTS realisasi_target_renja_program_individu
    ALTER COLUMN jenis_realisasi DROP NOT NULL;

ALTER TABLE IF EXISTS realisasi_target_renja_kegiatan_individu
    ALTER COLUMN jenis_realisasi DROP NOT NULL;

ALTER TABLE IF EXISTS realisasi_target_renja_subkegiatan_individu
    ALTER COLUMN jenis_realisasi DROP NOT NULL;

ALTER TABLE IF EXISTS realisasi_target_laporan_rb_general
    ALTER COLUMN jenis_realisasi DROP NOT NULL;

ALTER TABLE IF EXISTS realisasi_target_laporan_rb_tematik
    ALTER COLUMN jenis_realisasi DROP NOT NULL;
