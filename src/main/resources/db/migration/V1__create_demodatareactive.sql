CREATE TABLE dbo.demodatareactive (
    id INT IDENTITY(1, 1) NOT NULL CONSTRAINT pk_demodatareactive PRIMARY KEY,
    message NVARCHAR(200) NOT NULL
);

INSERT INTO dbo.demodatareactive (message)
VALUES
    (N'Spring WebFlux read this row through the mssqllib R2DBC driver.'),
    (N'Change this row with PUT /api/demodatareactive/{id}.');
