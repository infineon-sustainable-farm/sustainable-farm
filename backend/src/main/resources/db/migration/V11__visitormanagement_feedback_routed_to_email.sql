-- Visitor Management: a feedback response is routed by email to the person in charge of the
-- follow-up; "routed to" now holds that address, up to the 254 characters of an email address.
ALTER TABLE feedback ALTER COLUMN routed_to TYPE varchar(254);
