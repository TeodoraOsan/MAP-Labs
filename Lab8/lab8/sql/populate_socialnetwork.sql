-- 1. Curățăm tabelele și resetăm numărătorul de ID-uri la 1
TRUNCATE TABLE users RESTART IDENTITY CASCADE;

-- 2. Inserăm utilizatorii (sistemul va genera automat ID-urile 1, 2, 3, 4, 5)
INSERT INTO users (first_name, last_name) VALUES
    ('Ion', 'Popescu'),
    ('Maria', 'Ionescu'),
    ('George', 'Radu'),
    ('Elena', 'Dumitrescu'),
    ('Andrei', 'Stan');

-- 3. Inserăm prieteniile pe baza ID-urilor generate mai sus
INSERT INTO friendships (id1, id2, friends_from) VALUES
    (1, 2, '2026-10-19 10:30:00'),
    (2, 3, '2026-10-19 11:00:00'),
    (4, 5, '2026-10-20 14:15:30');

SELECT * FROM users;
SELECT * FROM friendships;

SELECT id, from_id, to_id, status, date
FROM friend_requests
ORDER BY id DESC;