ALTER TABLE knowledge_articles ADD COLUMN IF NOT EXISTS hits BIGINT NOT NULL DEFAULT 0;
ALTER TABLE users ADD COLUMN IF NOT EXISTS bio VARCHAR(500) DEFAULT '';
CREATE TABLE IF NOT EXISTS media (
 id BIGINT AUTO_INCREMENT PRIMARY KEY,
 article_id BIGINT REFERENCES knowledge_articles(id) ON DELETE CASCADE,
 user_id BIGINT REFERENCES users(id) ON DELETE CASCADE,
 kind VARCHAR(20) NOT NULL, mime VARCHAR(60) NOT NULL, payload BLOB NOT NULL,
 UNIQUE(article_id,kind), UNIQUE(user_id,kind)
);
CREATE TABLE IF NOT EXISTS feedback (
 article_id BIGINT REFERENCES knowledge_articles(id) ON DELETE CASCADE,
 user_id BIGINT REFERENCES users(id) ON DELETE CASCADE,
 vote INT DEFAULT 0, saved BOOLEAN DEFAULT FALSE, PRIMARY KEY(article_id,user_id)
);
CREATE TABLE IF NOT EXISTS replies (
 id BIGINT AUTO_INCREMENT PRIMARY KEY,
 article_id BIGINT NOT NULL REFERENCES knowledge_articles(id) ON DELETE CASCADE,
 user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
 body VARCHAR(2000) NOT NULL, posted TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE IF NOT EXISTS follows (
 fan BIGINT REFERENCES users(id) ON DELETE CASCADE,
 writer BIGINT REFERENCES users(id) ON DELETE CASCADE, PRIMARY KEY(fan,writer)
);
CREATE TABLE IF NOT EXISTS notices (
 id BIGINT AUTO_INCREMENT PRIMARY KEY,
 recipient BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
 actor BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
 article_id BIGINT REFERENCES knowledge_articles(id) ON DELETE CASCADE,
 event_type VARCHAR(30) NOT NULL, seen BOOLEAN DEFAULT FALSE,
 posted TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS recipient_idx ON notices(recipient,seen);
CREATE INDEX IF NOT EXISTS replies_idx ON replies(article_id);

ALTER TABLE users ADD COLUMN IF NOT EXISTS blocked BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE knowledge_articles ADD COLUMN IF NOT EXISTS stage VARCHAR(16) NOT NULL DEFAULT 'live';
ALTER TABLE knowledge_articles ADD COLUMN IF NOT EXISTS rich MEDIUMTEXT;
ALTER TABLE knowledge_articles ADD COLUMN IF NOT EXISTS tags VARCHAR(180) NOT NULL DEFAULT '';
ALTER TABLE knowledge_articles ADD COLUMN IF NOT EXISTS featured BOOLEAN NOT NULL DEFAULT FALSE;

CREATE TABLE IF NOT EXISTS letters (
 id BIGINT AUTO_INCREMENT PRIMARY KEY,
 sender BIGINT NOT NULL REFERENCES users(id),
 recipient BIGINT NOT NULL REFERENCES users(id),
 body VARCHAR(3000) NOT NULL,
 sent TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
 seen BOOLEAN NOT NULL DEFAULT FALSE,
 CHECK (sender<>recipient)
);
CREATE INDEX IF NOT EXISTS inbox_idx ON letters(recipient,sender,id);
CREATE INDEX IF NOT EXISTS sent_idx ON letters(sender,recipient,id);
CREATE TABLE IF NOT EXISTS reports (
 article_id BIGINT REFERENCES knowledge_articles(id) ON DELETE CASCADE,
 reporter BIGINT REFERENCES users(id),
 reason VARCHAR(500) NOT NULL,
 PRIMARY KEY(article_id,reporter)
);
CREATE TABLE IF NOT EXISTS settings (setting_key VARCHAR(50) PRIMARY KEY, enabled BOOLEAN NOT NULL);
CREATE TABLE IF NOT EXISTS topics (label VARCHAR(60) PRIMARY KEY);

CREATE TABLE IF NOT EXISTS quizzes (
 id BIGINT AUTO_INCREMENT PRIMARY KEY,
 author_id BIGINT NOT NULL REFERENCES users(id),
 title VARCHAR(140) NOT NULL
);
CREATE TABLE IF NOT EXISTS quiz_items (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, quiz_id BIGINT NOT NULL REFERENCES quizzes(id) ON DELETE CASCADE,
 prompt VARCHAR(400) NOT NULL, opt_a VARCHAR(180) NOT NULL, opt_b VARCHAR(180) NOT NULL,
 opt_c VARCHAR(180) NOT NULL, correct INT NOT NULL CHECK(correct BETWEEN 0 AND 2)
);
CREATE TABLE IF NOT EXISTS attempts (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, user_id BIGINT NOT NULL REFERENCES users(id),
 quiz_id BIGINT NOT NULL REFERENCES quizzes(id), score INT NOT NULL, total INT NOT NULL,
 taken TIMESTAMP DEFAULT CURRENT_TIMESTAMP, CHECK(score BETWEEN 0 AND total AND total>0)
);
CREATE INDEX IF NOT EXISTS attempt_idx ON attempts(user_id,quiz_id);
CREATE TABLE IF NOT EXISTS questions (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, author_id BIGINT NOT NULL REFERENCES users(id),
 title VARCHAR(180) NOT NULL, body VARCHAR(3000) NOT NULL, posted TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE IF NOT EXISTS answers (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, question_id BIGINT NOT NULL REFERENCES questions(id) ON DELETE CASCADE,
 author_id BIGINT NOT NULL REFERENCES users(id), body VARCHAR(3000) NOT NULL,
 accepted BOOLEAN DEFAULT FALSE NOT NULL, posted TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
CREATE OR REPLACE VIEW learning_scores AS
SELECT u.id,u.full_name,
 (select count(*) from knowledge_articles where author_id=u.id and stage='live')*10+
 (select count(*) from knowledge_articles a join feedback f on f.article_id=a.id where a.author_id=u.id and a.stage='live' and f.vote=1 and f.user_id<>u.id)*2+
 (select count(distinct question_id) from answers where author_id=u.id)*5+
 (select count(distinct quiz_id) from attempts where user_id=u.id and score*100>=total*70)*20 as points
FROM users u WHERE not u.blocked;

CREATE TABLE IF NOT EXISTS article_texts (
 article_id BIGINT NOT NULL REFERENCES knowledge_articles(id) ON DELETE CASCADE,
 lang VARCHAR(2) NOT NULL, title VARCHAR(255) NOT NULL, content TEXT NOT NULL,
 tags VARCHAR(180) NOT NULL, PRIMARY KEY(article_id,lang)
);
