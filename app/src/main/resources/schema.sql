CREATE TABLE IF NOT EXISTS users (
    user_id        BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name           VARCHAR(80)  NOT NULL,
    email          VARCHAR(190) NOT NULL UNIQUE,
    phone          VARCHAR(15),
    password_hash  VARCHAR(200) NOT NULL,
    account_status VARCHAR(20)  NOT NULL,
    email_verified BOOLEAN      NOT NULL,
    login_version  INT          NOT NULL,
    created_at     TIMESTAMP    NOT NULL
);

CREATE TABLE IF NOT EXISTS email_links (
    link_id     BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id     BIGINT      NOT NULL,
    purpose     VARCHAR(20) NOT NULL,
    fingerprint CHAR(64)    NOT NULL UNIQUE,
    expires_at  TIMESTAMP   NOT NULL,
    CONSTRAINT fk_link_user FOREIGN KEY (user_id) REFERENCES users (user_id)
);

CREATE TABLE IF NOT EXISTS lost_reports (
    lost_id            BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id            BIGINT       NOT NULL,
    category           VARCHAR(30)  NOT NULL,
    colour             VARCHAR(20)  NOT NULL,
    brand              VARCHAR(60),
    name_on_item       VARCHAR(80),
    description        VARCHAR(600) NOT NULL,
    photo              VARCHAR(60),
    date_lost          DATE         NOT NULL,
    area_name          VARCHAR(120) NOT NULL,
    latitude           DOUBLE       NOT NULL,
    longitude          DOUBLE       NOT NULL,
    search_distance_km INT          NOT NULL,
    status             VARCHAR(20)  NOT NULL,
    created_at         TIMESTAMP    NOT NULL,
    embedding          VARBINARY(1536),
    open_until         DATE         NOT NULL,
    asked_on           DATE,
    closed_on          DATE,
    version            INT          NOT NULL,
    CONSTRAINT fk_lost_user FOREIGN KEY (user_id) REFERENCES users (user_id)
);

CREATE TABLE IF NOT EXISTS found_reports (
    found_id     BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id      BIGINT       NOT NULL,
    category     VARCHAR(30)  NOT NULL,
    colour       VARCHAR(20)  NOT NULL,
    brand        VARCHAR(60),
    name_on_item VARCHAR(80),
    description  VARCHAR(600) NOT NULL,
    photo        VARCHAR(60),
    date_found   DATE         NOT NULL,
    area_name    VARCHAR(120) NOT NULL,
    latitude     DOUBLE       NOT NULL,
    longitude    DOUBLE       NOT NULL,
    return_way   VARCHAR(20)  NOT NULL,
    place_note   VARCHAR(200),
    question_1   VARCHAR(150) NOT NULL,
    question_2   VARCHAR(150),
    status       VARCHAR(20)  NOT NULL,
    created_at   TIMESTAMP    NOT NULL,
    embedding    VARBINARY(1536),
    open_until   DATE         NOT NULL,
    asked_on     DATE,
    closed_on    DATE,
    version      INT          NOT NULL,
    CONSTRAINT fk_found_user FOREIGN KEY (user_id) REFERENCES users (user_id)
);

CREATE TABLE IF NOT EXISTS safe_places (
    place_id  BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name      VARCHAR(120) NOT NULL,
    type      VARCHAR(40)  NOT NULL,
    latitude  DOUBLE       NOT NULL,
    longitude DOUBLE       NOT NULL
);

CREATE TABLE IF NOT EXISTS matches (
    match_id      BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
    lost_id       BIGINT      NOT NULL,
    found_id      BIGINT      NOT NULL,
    similarity    DOUBLE      NOT NULL,
    result        VARCHAR(20) NOT NULL,
    ai_reason     VARCHAR(300),
    checked_by_ai BOOLEAN     NOT NULL,
    created_at    TIMESTAMP   NOT NULL,
    CONSTRAINT uq_match UNIQUE (lost_id, found_id),
    CONSTRAINT fk_match_lost FOREIGN KEY (lost_id) REFERENCES lost_reports (lost_id),
    CONSTRAINT fk_match_found FOREIGN KEY (found_id) REFERENCES found_reports (found_id)
);

CREATE TABLE IF NOT EXISTS claims (
    claim_id        BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
    lost_id         BIGINT      NOT NULL,
    found_id        BIGINT      NOT NULL,
    answer_1        VARCHAR(200) NOT NULL,
    answer_2        VARCHAR(200),
    status          VARCHAR(20) NOT NULL,
    owner_confirmed BOOLEAN     NOT NULL,
    owner_returned  BOOLEAN     NOT NULL,
    finder_returned BOOLEAN     NOT NULL,
    held_by         BIGINT,
    accepted_on     DATE,
    reminded_on     DATE,
    created_at      TIMESTAMP   NOT NULL,
    version         INT         NOT NULL,
    CONSTRAINT uq_claim UNIQUE (lost_id, found_id),
    CONSTRAINT fk_claim_lost FOREIGN KEY (lost_id) REFERENCES lost_reports (lost_id),
    CONSTRAINT fk_claim_found FOREIGN KEY (found_id) REFERENCES found_reports (found_id)
);

CREATE TABLE IF NOT EXISTS problem_reports (
    problem_id BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    claim_id   BIGINT       NOT NULL,
    raised_by  BIGINT       NOT NULL,
    about_user BIGINT       NOT NULL,
    reason     VARCHAR(300) NOT NULL,
    raised_at  TIMESTAMP    NOT NULL,
    CONSTRAINT fk_problem_claim FOREIGN KEY (claim_id) REFERENCES claims (claim_id),
    CONSTRAINT fk_problem_by FOREIGN KEY (raised_by) REFERENCES users (user_id),
    CONSTRAINT fk_problem_about FOREIGN KEY (about_user) REFERENCES users (user_id)
);

CREATE TABLE IF NOT EXISTS item_history (
    history_id BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    found_id   BIGINT       NOT NULL,
    event      VARCHAR(100) NOT NULL,
    event_time TIMESTAMP    NOT NULL,
    CONSTRAINT fk_history_found FOREIGN KEY (found_id) REFERENCES found_reports (found_id)
);
