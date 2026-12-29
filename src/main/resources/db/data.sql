USE invotime;

-- INV-6: Pocetni podaci za InvoTime

INSERT INTO uloge (naziv)
SELECT 'ADMIN'
    WHERE NOT EXISTS (SELECT 1 FROM uloge WHERE naziv = 'ADMIN');

INSERT INTO uloge (naziv)
SELECT 'RACUNOVODJA'
    WHERE NOT EXISTS (SELECT 1 FROM uloge WHERE naziv = 'RACUNOVODJA');

INSERT INTO uloge (naziv)
SELECT 'RADNIK'
    WHERE NOT EXISTS (SELECT 1 FROM uloge WHERE naziv = 'RADNIK');

INSERT INTO odjeli (naziv, aktivan)
SELECT 'Metalne konstrukcije', 1
    WHERE NOT EXISTS (SELECT 1 FROM odjeli WHERE naziv = 'Metalne konstrukcije');

INSERT INTO odjeli (naziv, aktivan)
SELECT 'Fitness', 1
    WHERE NOT EXISTS (SELECT 1 FROM odjeli WHERE naziv = 'Fitness');

-- Podaci firme (firma_id = 1)
INSERT INTO podaci_firme (
    firma_id, naziv, adresa, grad, postanski_broj, drzava,
    jib, pdv_broj, iban, naziv_banke, email, telefon, aktivna
)
SELECT
    1, 'M. S. COMPANY d.o.o.', 'Industrijska zona bb', 'Zenica', '72000', 'Bosna i Hercegovina',
    '4218000000001', '218000000001', 'BA391610000000000011', 'Raiffeisen Bank d.d.',
    'info@mscompany.ba', '+387 32 000 001', TRUE
    WHERE NOT EXISTS (SELECT 1 FROM podaci_firme WHERE firma_id = 1);

-- Pocetni administrator (zaposlenik_id = 1, korisnik_id = 1; lozinka: admin123)
INSERT INTO zaposlenici (
    zaposlenik_id, odjel_id, ime, prezime, email, telefon,
    datum_zaposlenja, aktivan, pozicija, satnica
)
SELECT
    1,
    (SELECT odjel_id FROM odjeli WHERE naziv = 'Metalne konstrukcije' LIMIT 1),
    'Admin', 'Sistema', 'admin@mscompany.ba', '+387 61 000 001',
    '2026-01-01', TRUE, 'Administrator', 20.00
WHERE NOT EXISTS (SELECT 1 FROM zaposlenici WHERE zaposlenik_id = 1);

INSERT INTO korisnici (
    korisnik_id, zaposlenik_id, uloga_id, korisnicko_ime, lozinka_hash, aktivan
)
SELECT
    1,
    1,
    (SELECT uloga_id FROM uloge WHERE naziv = 'ADMIN' LIMIT 1),
    'admin',
    '$2a$12$4Ue58FSj0qeRgQLxOv3z.uNQWCkp4QY4YqjQQHyOe0pY1PirjDKeq',
    TRUE
WHERE NOT EXISTS (SELECT 1 FROM korisnici WHERE korisnik_id = 1);

-- Pocetni klijent (klijent_id = 1)
INSERT INTO klijenti (
    klijent_id, naziv, adresa, grad, drzava, jib, pdv_broj, email, telefon, aktivan
)
SELECT
    1, 'Demo Klijent d.o.o.', 'Zmaja od Bosne 10', 'Sarajevo', 'Bosna i Hercegovina',
    '4200000000001', '200000000001', 'kontakt@demoklijent.ba', '+387 33 000 001', TRUE
    WHERE NOT EXISTS (SELECT 1 FROM klijenti WHERE klijent_id = 1);

-- Pocetni artikal (artikal_id = 1)
INSERT INTO artikli (
    artikal_id, sifra, naziv, opis, tip, jedinica_mjere, cijena_bez_pdv, pdv_stopa, aktivan
)
SELECT
    1, 'USL-001', 'Izrada metalnih konstrukcija', 'Standardna usluga izrade i montaže',
    'USLUGA', 'sat', 50.00, 17.00, TRUE
    WHERE NOT EXISTS (SELECT 1 FROM artikli WHERE artikal_id = 1);

SELECT * FROM uloge;
SELECT * FROM odjeli;
SELECT firma_id, naziv, aktivna FROM podaci_firme;
SELECT korisnik_id, korisnicko_ime, aktivan FROM korisnici;
SELECT klijent_id, naziv, aktivan FROM klijenti;
SELECT artikal_id, sifra, naziv, aktivan FROM artikli;