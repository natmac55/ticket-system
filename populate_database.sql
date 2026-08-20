BEGIN TRANSACTION;

INSERT INTO "categories" ("category_id","category_name","description")
VALUES (1,'Technical Issue','Problems relating to software, hardware or access');

INSERT INTO "categories" ("category_id","category_name","description")
VALUES (2,'Account Support','Issues relating to user accounts or permissions');

INSERT INTO "categories" ("category_id","category_name","description")
VALUES (3,'General Enquiry','General questions or requests');

INSERT INTO "roles" ("role_id","role_name","description")
VALUES (1,'Admin','Can manage users, roles, tickets, categories and system settings');

INSERT INTO "roles" ("role_id","role_name","description")
VALUES (2,'SupportAgent','Can view, update, categorise and respond to tickets');

INSERT INTO "roles" ("role_id","role_name","description")
VALUES (3,'Customer','Can create and view their own tickets');

INSERT INTO "status" ("status_id","status_name","description")
VALUES (1,'Open','Ticket has been created but not yet worked on');

INSERT INTO "status" ("status_id","status_name","description")
VALUES (2,'In Progress','Ticket is currently being handled');

INSERT INTO "status" ("status_id","status_name","description")
VALUES (3,'Resolved','Ticket has been resolved');

INSERT INTO "status" ("status_id","status_name","description")
VALUES (4,'Closed','Ticket has been completed and closed');

INSERT INTO "users" (
    "user_id",
    "first_name",
    "second_name",
    "email",
    "password_hash"
)
VALUES (
    1,
    'Demo',
    'User',
    'demo@example.com',
    'prototype_only'
);

INSERT INTO "user_roles" ("user_id","role_id")
VALUES (1,3);

COMMIT;