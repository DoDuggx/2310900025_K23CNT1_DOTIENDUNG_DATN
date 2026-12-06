ALTER TABLE users
    ADD CONSTRAINT ck_users_role_canonical CHECK (role COLLATE utf8mb4_0900_as_cs IN ('CUSTOMER', 'ADMIN'));
