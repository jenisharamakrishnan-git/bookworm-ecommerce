-- Sample data for Book Worm. Executed on every start-up (spring.sql.init.mode=always),
-- so every statement is idempotent via ON CONFLICT DO NOTHING.

-- ---------------------------------------------------------------- user
-- test@bookworm.com / Password123!  (BCrypt hash), 200 gift points
INSERT INTO users (id, name, email, password_hash, phone, gift_points, created_at) VALUES
('11111111-1111-1111-1111-111111111111', 'Test User', 'test@bookworm.com',
 '$2a$10$ssgWneNm18nvFCuiJqIvB.swJdRyT8zbdUxA2VHP4Nbt1gLNzdMoi', '+919876543210', 200, NOW())
ON CONFLICT DO NOTHING;

INSERT INTO addresses (id, user_id, label, full_name, phone, line1, line2, city, state, postal_code, country, is_default) VALUES
('22222222-2222-2222-2222-222222222222', '11111111-1111-1111-1111-111111111111', 'Home', 'Test User',
 '+919876543210', '12 MG Road', 'Near Central Park', 'Bengaluru', 'Karnataka', '560001', 'India', TRUE)
ON CONFLICT DO NOTHING;

-- ---------------------------------------------------------------- coupons
INSERT INTO coupons (id, code, discount_percent, max_discount, min_order_amount, active, expires_at) VALUES
('33333333-3333-3333-3333-333333333333', 'WELCOME10', 10, 200.00, 299.00, TRUE, NULL)
ON CONFLICT DO NOTHING;

-- ---------------------------------------------------------------- authors
INSERT INTO authors (id, name, bio, photo_url) VALUES
('a0000000-0000-0000-0000-000000000001', 'Isabel Marlowe',
 'Isabel Marlowe writes contemporary romance set in small coastal towns. Her debut novel was a regional bestseller and she lives in Cornwall with two rescue greyhounds.', NULL),
('a0000000-0000-0000-0000-000000000002', 'Daniel Okafor',
 'Daniel Okafor is a former journalist turned novelist whose historical romances have been translated into twelve languages.', NULL),
('a0000000-0000-0000-0000-000000000003', 'Priya Raman',
 'Priya Raman is a crime writer from Chennai. Her detective series featuring Inspector Meena Iyer has been adapted for television.', NULL),
('a0000000-0000-0000-0000-000000000004', 'Henrik Lindqvist',
 'Henrik Lindqvist is a Swedish author of atmospheric thrillers and a former forensic accountant.', NULL),
('a0000000-0000-0000-0000-000000000005', 'Amara Voss',
 'Amara Voss holds a PhD in astrophysics and writes hard science fiction about first contact and deep-space exploration.', NULL),
('a0000000-0000-0000-0000-000000000006', 'Kenji Watanabe',
 'Kenji Watanabe is a Tokyo-based author of speculative fiction exploring artificial intelligence and memory.', NULL),
('a0000000-0000-0000-0000-000000000007', 'Dr. Laura Bennett',
 'Laura Bennett is a historian and professor of economic history who writes accessible narrative non-fiction.', NULL),
('a0000000-0000-0000-0000-000000000008', 'Rohan Mehta',
 'Rohan Mehta is a science journalist and the author of several bestselling books on the human brain and behaviour.', NULL),
('a0000000-0000-0000-0000-000000000009', 'Sofia Alvarez',
 'Sofia Alvarez is a certified habit coach and speaker who helps professionals build sustainable routines.', NULL),
('a0000000-0000-0000-0000-000000000010', 'Marcus Reid',
 'Marcus Reid is a performance psychologist and former competitive athlete who writes about focus and resilience.', NULL)
ON CONFLICT DO NOTHING;

-- ---------------------------------------------------------------- books (2 per category)
INSERT INTO books (id, title, author_id, isbn, category, brand, language, format, price, mrp, average_rating,
                   description, pages, published_date, stock_quantity, cover_image_url) VALUES
-- Romance
('b0000000-0000-0000-0000-000000000001', 'Tides of Us', 'a0000000-0000-0000-0000-000000000001', '9780000000011',
 'Romance', 'Harbor Light Press', 'en', 'PAPERBACK', 349.00, 399.00, 4.5,
 'A marine biologist returns to her hometown and rekindles an old love against the backdrop of a stormy Cornish winter.',
 320, '2022-05-10', 40, NULL),
('b0000000-0000-0000-0000-000000000002', 'Letters from Lisbon', 'a0000000-0000-0000-0000-000000000002', '9780000000028',
 'Romance', 'Meridian Books', 'en', 'HARDCOVER', 549.00, 649.00, 4.2,
 'Two strangers exchange letters across decades in this sweeping historical love story set in Portugal.',
 412, '2021-02-14', 25, NULL),
-- Mystery
('b0000000-0000-0000-0000-000000000003', 'The Silent Courtyard', 'a0000000-0000-0000-0000-000000000003', '9780000000035',
 'Mystery', 'Nightjar Publishing', 'en', 'PAPERBACK', 299.00, 349.00, 4.4,
 'Inspector Meena Iyer investigates a death in a locked courtyard that nobody claims to have entered.',
 288, '2023-01-20', 60, NULL),
('b0000000-0000-0000-0000-000000000004', 'Ledger of Shadows', 'a0000000-0000-0000-0000-000000000004', '9780000000042',
 'Mystery', 'Nightjar Publishing', 'en', 'EBOOK', 199.00, 299.00, 4.0,
 'A forensic accountant follows a trail of falsified books to a murder nobody wanted solved.',
 356, '2020-09-03', 100, NULL),
-- Sci-Fi
('b0000000-0000-0000-0000-000000000005', 'Beyond the Kuiper Gate', 'a0000000-0000-0000-0000-000000000005', '9780000000059',
 'Sci-Fi', 'Orbit Horizon', 'en', 'PAPERBACK', 399.00, 450.00, 4.7,
 'A crew of eight crosses the edge of the solar system and receives a signal that should be impossible.',
 464, '2022-11-08', 35, NULL),
('b0000000-0000-0000-0000-000000000006', 'The Memory Archivist', 'a0000000-0000-0000-0000-000000000006', '9780000000066',
 'Sci-Fi', 'Orbit Horizon', 'en', 'HARDCOVER', 599.00, 699.00, 4.3,
 'In a city where memories can be traded, one archivist discovers a record that was never meant to exist.',
 380, '2023-04-17', 18, NULL),
-- Non-Fiction
('b0000000-0000-0000-0000-000000000007', 'Coins, Kings and Crashes', 'a0000000-0000-0000-0000-000000000007', '9780000000073',
 'Non-Fiction', 'Lantern Academic', 'en', 'PAPERBACK', 449.00, 499.00, 4.6,
 'A readable history of money, from clay tablets to digital currency, and the crises that shaped it.',
 392, '2021-08-30', 50, NULL),
('b0000000-0000-0000-0000-000000000008', 'The Wandering Mind', 'a0000000-0000-0000-0000-000000000008', '9780000000080',
 'Non-Fiction', 'Lantern Academic', 'en', 'EBOOK', 249.00, 349.00, 4.1,
 'What neuroscience tells us about attention, daydreaming and why we cannot stop thinking about thinking.',
 304, '2020-03-12', 200, NULL),
-- Self-Help
('b0000000-0000-0000-0000-000000000009', 'One Percent Better', 'a0000000-0000-0000-0000-000000000009', '9780000000097',
 'Self-Help', 'Spark Reads', 'en', 'PAPERBACK', 279.00, 325.00, 4.5,
 'A practical guide to building small daily habits that compound into lasting change.',
 240, '2022-01-05', 80, NULL),
('b0000000-0000-0000-0000-000000000010', 'Deep Calm', 'a0000000-0000-0000-0000-000000000010', '9780000000103',
 'Self-Help', 'Spark Reads', 'en', 'AUDIOBOOK', 329.00, 399.00, 4.2,
 'Techniques from sports psychology for staying focused and composed under pressure.',
 0, '2023-06-22', 150, NULL)
ON CONFLICT DO NOTHING;

-- ---------------------------------------------------------------- reviews
INSERT INTO reviews (id, book_id, reviewer_name, rating, title, comment, created_at) VALUES
('c0000000-0000-0000-0000-000000000001', 'b0000000-0000-0000-0000-000000000001', 'Anita K.', 5,
 'Could not put it down', 'Warm, funny and beautifully set. I finished it in one weekend.', NOW() - INTERVAL '20' DAY),
('c0000000-0000-0000-0000-000000000002', 'b0000000-0000-0000-0000-000000000003', 'Ravi S.', 4,
 'Clever plot', 'The locked courtyard puzzle kept me guessing until the final chapters.', NOW() - INTERVAL '12' DAY),
('c0000000-0000-0000-0000-000000000003', 'b0000000-0000-0000-0000-000000000005', 'Meera P.', 5,
 'Hard sci-fi done right', 'Scientifically grounded and genuinely moving. Highly recommended.', NOW() - INTERVAL '8' DAY),
('c0000000-0000-0000-0000-000000000004', 'b0000000-0000-0000-0000-000000000007', 'Tom W.', 5,
 'History made fun', 'Finally an economics book that reads like a story.', NOW() - INTERVAL '30' DAY),
('c0000000-0000-0000-0000-000000000005', 'b0000000-0000-0000-0000-000000000009', 'Neha D.', 4,
 'Practical and short', 'Simple ideas that actually stick. The weekly review template helped a lot.', NOW() - INTERVAL '5' DAY)
ON CONFLICT DO NOTHING;
