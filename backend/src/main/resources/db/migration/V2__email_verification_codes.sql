create table email_verification_codes (
    id bigint not null auto_increment,
    email varchar(160) not null,
    purpose varchar(32) not null,
    code_hash varchar(100) not null,
    expires_at timestamp(6) not null,
    consumed_at timestamp(6),
    created_at timestamp(6) not null,
    ip_address varchar(64),
    primary key (id)
);

create index idx_email_verification_codes_email_purpose on email_verification_codes (email, purpose);
create index idx_email_verification_codes_expires_at on email_verification_codes (expires_at);