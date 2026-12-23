INSERT INTO desks (name, location_note, active) VALUES
    ('Library desk', 'Main library entrance counter', TRUE),
    ('Main gate security desk', 'Main gate security booth', TRUE),
    ('CSE department office', 'Block A, ground floor', TRUE);

INSERT INTO places (name, active) VALUES
    ('Library', TRUE),
    ('Canteen', TRUE),
    ('Main gate', TRUE),
    ('Parking', TRUE),
    ('Ground', TRUE),
    ('Auditorium', TRUE),
    ('Block A', TRUE),
    ('Block B', TRUE);

INSERT INTO categories (name, risk_level, is_id_card, min_questions, requires_public_photo) VALUES
    ('Water bottle', 'LOW', FALSE, 0, TRUE),
    ('Umbrella', 'LOW', FALSE, 0, TRUE),
    ('Notebook or books', 'LOW', FALSE, 0, TRUE),
    ('Lunch box', 'LOW', FALSE, 0, TRUE),
    ('Earphones', 'MEDIUM', FALSE, 2, TRUE),
    ('Calculator', 'MEDIUM', FALSE, 2, TRUE),
    ('Keys', 'MEDIUM', FALSE, 2, TRUE),
    ('Charger or power bank', 'MEDIUM', FALSE, 2, TRUE),
    ('Phone', 'HIGH', FALSE, 3, FALSE),
    ('Wallet', 'HIGH', FALSE, 3, FALSE),
    ('Laptop or tablet', 'HIGH', FALSE, 3, FALSE),
    ('Bag', 'HIGH', FALSE, 3, FALSE),
    ('Documents', 'HIGH', FALSE, 3, FALSE),
    ('ID card', 'HIGH', TRUE, 0, FALSE);

INSERT INTO question_templates (category_id, question_text, hard_to_guess, active)
SELECT c.id, q.question_text, q.hard_to_guess, TRUE
FROM categories c
JOIN (VALUES
    ('Phone', 'Back case colour', FALSE),
    ('Phone', 'Lock screen wallpaper', TRUE),
    ('Phone', 'Any sticker, crack or scratch', FALSE),
    ('Phone', 'Brand and model', FALSE),
    ('Wallet', 'Colour', FALSE),
    ('Wallet', 'A card inside (which one)', TRUE),
    ('Wallet', 'A note or photo inside', TRUE),
    ('Earphones', 'Brand and colour', FALSE),
    ('Earphones', 'Case colour', FALSE),
    ('Earphones', 'Any mark or scratch', FALSE),
    ('Calculator', 'Brand and model', FALSE),
    ('Calculator', 'Any sticker, name or scratch', FALSE),
    ('Keys', 'Keychain description', FALSE),
    ('Keys', 'Number and type of keys', FALSE),
    ('Charger or power bank', 'Brand and colour', FALSE),
    ('Charger or power bank', 'Any mark, tape or scratch', FALSE),
    ('Laptop or tablet', 'Brand and colour', FALSE),
    ('Laptop or tablet', 'Stickers or marks on the lid', TRUE),
    ('Laptop or tablet', 'Screen size or sleeve colour', FALSE),
    ('Bag', 'Colour and brand', FALSE),
    ('Bag', 'An item inside a pocket', TRUE),
    ('Bag', 'Any tag, pin or damage', FALSE),
    ('Documents', 'Document type', FALSE),
    ('Documents', 'Folder or envelope colour', FALSE),
    ('Documents', 'Name or number on the document', TRUE)
) AS q(category_name, question_text, hard_to_guess)
ON c.name = q.category_name;
