create table outcome_fingerprints (
    project_id bigint not null,
    sha256 char(64) not null,
    outcome_id bigint not null,
    storage_key varchar(255) not null,
    primary key (project_id, sha256),
    constraint fk_fingerprint_outcome foreign key (outcome_id) references outcomes(id) on delete cascade
);
create index idx_fingerprint_outcome on outcome_fingerprints(outcome_id);
