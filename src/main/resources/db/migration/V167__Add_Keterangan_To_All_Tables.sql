ALTER TABLE IF EXISTS tujuans
    ADD COLUMN IF NOT EXISTS keterangan TEXT NULL;

ALTER TABLE IF EXISTS sasarans
    ADD COLUMN IF NOT EXISTS keterangan TEXT NULL;

ALTER TABLE IF EXISTS renaksi
    ADD COLUMN IF NOT EXISTS keterangan TEXT NULL;

ALTER TABLE IF EXISTS indikator_rekin
    ADD COLUMN IF NOT EXISTS keterangan TEXT NULL;

ALTER TABLE IF EXISTS target_indikator_rekin
    ADD COLUMN IF NOT EXISTS keterangan TEXT NULL;

ALTER TABLE IF EXISTS realisasi_target_tujuan_opd
    ADD COLUMN IF NOT EXISTS keterangan TEXT NULL;

ALTER TABLE IF EXISTS realisasi_target_rekin_individu
    ADD COLUMN IF NOT EXISTS keterangan TEXT NULL;

ALTER TABLE IF EXISTS realisasi_target_sasaran_opd
    ADD COLUMN IF NOT EXISTS keterangan TEXT NULL;

ALTER TABLE IF EXISTS realisasi_target_renja_program_opd
    ADD COLUMN IF NOT EXISTS keterangan TEXT NULL;

ALTER TABLE IF EXISTS realisasi_target_renja_kegiatan_opd
    ADD COLUMN IF NOT EXISTS keterangan TEXT NULL;

ALTER TABLE IF EXISTS realisasi_target_renja_subkegiatan_opd
    ADD COLUMN IF NOT EXISTS keterangan TEXT NULL;

ALTER TABLE IF EXISTS realisasi_target_renja_program_individu
    ADD COLUMN IF NOT EXISTS keterangan TEXT NULL;

ALTER TABLE IF EXISTS realisasi_target_renja_kegiatan_individu
    ADD COLUMN IF NOT EXISTS keterangan TEXT NULL;

ALTER TABLE IF EXISTS realisasi_target_renja_subkegiatan_individu
    ADD COLUMN IF NOT EXISTS keterangan TEXT NULL;

ALTER TABLE IF EXISTS realisasi_target_renaksi_individu
    ADD COLUMN IF NOT EXISTS keterangan TEXT NULL;

ALTER TABLE IF EXISTS realisasi_target_laporan_rb_general
    ADD COLUMN IF NOT EXISTS keterangan TEXT NULL;

ALTER TABLE IF EXISTS realisasi_target_laporan_rb_tematik
    ADD COLUMN IF NOT EXISTS keterangan TEXT NULL;

ALTER TABLE IF EXISTS realisasi_target_renaksi_opd
    ADD COLUMN IF NOT EXISTS keterangan TEXT NULL;
