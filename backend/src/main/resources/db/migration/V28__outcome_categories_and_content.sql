CREATE TABLE outcome_categories (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    project_id BIGINT NOT NULL,
    name VARCHAR(80) NOT NULL,
    description VARCHAR(2000),
    CONSTRAINT fk_outcome_category_project FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE CASCADE,
    CONSTRAINT uq_outcome_category_name UNIQUE (project_id, name)
);
ALTER TABLE outcomes ADD COLUMN category_id BIGINT;
ALTER TABLE outcomes ADD COLUMN content LONGTEXT;
ALTER TABLE outcomes ADD COLUMN document_text LONGTEXT;
ALTER TABLE outcomes ADD CONSTRAINT fk_outcome_category FOREIGN KEY (category_id) REFERENCES outcome_categories(id) ON DELETE SET NULL;
