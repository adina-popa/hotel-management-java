-- PROYECTO INTERMODULAR - HOTEL PLAZA CENTRAL
-- ADINA ANDREEA POPA 1ºDAM
-- SENTENCIAS DDL

-- UTILIZAR EL MYSQL COMMAND LINE UNICODE POR LAS TILDES

-- BORRO LA BASE DE DATOS SI YA EXISTE
DROP DATABASE IF EXISTS HOTEL;

-- CREO LA BASE DE DATOS
CREATE DATABASE HOTEL CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- ME POSICIONO EN LA BASE DE DATOS
USE HOTEL;


-- QUITO LA TABLA PERSONA Y AÑADO LOS ATRIBUTOS DIRECTAMENTE A CLIENTE

-- CREO LA TABLA CLIENTE 
CREATE TABLE clientes (
	id_cli INT AUTO_INCREMENT,
	dni VARCHAR(10) NOT NULL UNIQUE,
	nombre VARCHAR(50),
	apellidos VARCHAR(80),
	telefono VARCHAR(12),
	email VARCHAR(100) NOT NULL UNIQUE,
	
	CONSTRAINT pk_id_cli PRIMARY KEY(id_cli)
);

-- CREO LA TABLA HABITACION 
CREATE TABLE habitaciones (
	id_hab INT PRIMARY KEY AUTO_INCREMENT,
	num INT NOT NULL UNIQUE,
	precio DECIMAL(6,2),
	estado VARCHAR(20) NOT NULL DEFAULT 'Libre',
	
	CONSTRAINT ck_estado_hab CHECK (estado IN ('Ocupada', 'Libre'))
);

-- CREO LA TABLA RESERVA 
CREATE TABLE reservas (
	id_res INT PRIMARY KEY AUTO_INCREMENT,
	fecha_entrada DATE,
	fecha_salida DATE,
	estado VARCHAR(20),
	precio_total DECIMAL(6,2),
	num_pers INT,
	id_cli INT,
	
	CONSTRAINT fk_id_cli_res FOREIGN KEY(id_cli) REFERENCES clientes(id_cli) ON DELETE CASCADE,
	CONSTRAINT ck_estado_res CHECK (estado IN ('Confirmada', 'Cancelada', 'Finalizada'))
);

-- CREO LA TABLA INTERMEDIA RESERVA_HAB (relacionada con RESERVA y HABITACION)
CREATE TABLE reserva_hab (
	id_res INT,
	id_hab INT,
	
	CONSTRAINT pk_id_res_hab PRIMARY KEY(id_res, id_hab),
	CONSTRAINT fk_id_res_hab FOREIGN KEY(id_res) REFERENCES reservas(id_res) ON DELETE CASCADE,
	CONSTRAINT fk_id_hab FOREIGN KEY(id_hab) REFERENCES habitaciones(id_hab) ON DELETE CASCADE
);

-- CREO LA TABLA USUARIOS
CREATE TABLE usuarios (
    id_usuario INT AUTO_INCREMENT PRIMARY KEY,
    usuario VARCHAR(20) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    rol VARCHAR(20) NOT NULL,
	
	CONSTRAINT ck_rol CHECK (rol IN ('ADMIN', 'RECEPCIONISTA'))
);


-- INSERTAMOS CLIENTES
INSERT INTO clientes (dni, nombre, apellidos, telefono, email) VALUES
('12345678A', 'Ana', 'García López', '600123456', 'ana@gmail.com'),
('23456789B', 'Luis', 'Martínez Pérez', '601234567', 'luis@gmail.com'),
('34567890C', 'Marta', 'Sánchez Ruiz', '602345678', 'marta@gmail.com'),
('45678901D', 'Pedro', 'Ramírez Díaz', '603456789', 'pedro@gmail.com'),
('56789012E', 'Laura', 'Hernández Gómez', '604567890', 'laura@hotmail.com'),
('67890123F', 'Javier', 'López Torres', '605678901', 'javier@gmail.com'),
('78901234G', 'Sofía', 'Díaz Morales', '606789012', 'sofia@gmail.com'),
('89012345H', 'Diego', 'Castro Ruiz', '607890123', 'diego@hotmail.com'),
('11111111A', 'Hugo', 'López Martín', '600111111', 'hugo.lopez@gmail.com'),
('22222222B', 'Marina', 'Gómez Ruiz', '600222222', 'marina.gomez@hotmail.com'),
('33333333C', 'Alba', 'Serrano Díaz', '600333333', 'alba.serrano@outlook.com'),
('44444444D', 'Daniel', 'Ruiz Navarro', '600444444', 'daniel.ruiz@yahoo.com'),
('55555555E', 'Irene', 'Castro Molina', '600555555', 'irene.castro@gmail.com'),
('66666666F', 'Adrián', 'Vega Torres', '600666666', 'adrian.vega@hotmail.com'),
('77777777G', 'Noa', 'Ramírez Soto', '600777777', 'noa.ramirez@outlook.com'),
('88888888H', 'Víctor', 'Pérez Gil', '600888888', 'victor.perez@gmail.com'),
('99999999J', 'Carla', 'Moreno León', '600999999', 'carla.moreno@yahoo.com'),
('10101010K', 'Óscar', 'Navarro Ruiz', '601010101', 'oscar.navarro@gmail.com'),
('12121212L', 'Marta', 'Santos Díaz', '601212121', 'marta.santos@hotmail.com'),
('13131313M', 'Jorge', 'Molina Castro', '601313131', 'jorge.molina@outlook.com'),
('14141414N', 'Clara', 'Ortega Vega', '601414141', 'clara.ortega@gmail.com'),
('15151515O', 'Pablo', 'Sanz Romero', '601515151', 'pablo.sanz@yahoo.com'),
('16161616P', 'Lucía', 'Iglesias Mora', '601616161', 'lucia.iglesias@hotmail.com'),
('17171717Q', 'Sergio', 'Cano Pérez', '601717171', 'sergio.cano@gmail.com'),
('18181818R', 'Aitana', 'Flores Ruiz', '601818181', 'aitana.flores@outlook.com'),
('19191919S', 'Raúl', 'Herrera Gil', '601919191', 'raul.herrera@yahoo.com'),
('20202020T', 'Nuria', 'Domínguez León', '602020202', 'nuria.dominguez@gmail.com'),
('21212121U', 'Diego', 'Reyes Vargas', '602121212', 'diego.reyes@hotmail.com');


-- INSERTAMOS HABITACIONES
INSERT INTO habitaciones (num, precio, estado) VALUES
(101, 50.00, 'Libre'),
(102, 60.00, 'Ocupada'),
(103, 55.00, 'Libre'),
(104, 70.00, 'Libre'),
(105, 75.00, 'Ocupada'),
(106, 80.00, 'Libre'),
(107, 65.00, 'Libre'),
(108, 90.00, 'Libre'),
(109, 85.00, 'Libre'),
(110, 95.00, 'Ocupada'),
(111, 100.00, 'Libre'),
(112, 110.00, 'Libre'),
(113, 120.00, 'Ocupada'),
(114, 130.00, 'Libre'),
(115, 140.00, 'Libre'),
(116, 150.00, 'Libre'),
(117, 160.00, 'Ocupada'),
(118, 170.00, 'Libre'),
(119, 180.00, 'Libre'),
(120, 200.00, 'Libre'),
(121, 220.00, 'Ocupada'),
(122, 240.00, 'Libre'),
(123, 260.00, 'Libre');

-- INSERTAMOS RESERVAS
INSERT INTO reservas (fecha_entrada, fecha_salida, estado, precio_total, num_pers, id_cli) VALUES
('2026-03-10','2026-03-12','Finalizada',100.00,2,1),   -- ID 1
('2026-03-12','2026-03-14','Finalizada',120.00,2,2),   -- ID 2
('2026-03-15','2026-03-18','Confirmada',180.00,3,3),   -- ID 3
('2026-03-18','2026-03-20','Cancelada',110.00,2,4),    -- ID 4
('2026-03-21','2026-03-24','Confirmada',200.00,4,5),   -- ID 5
('2026-03-25','2026-03-27','Confirmada',150.00,2,6),   -- ID 6
('2026-03-28','2026-03-30','Finalizada',140.00,2,7),   -- ID 7
('2026-04-01','2026-04-04','Confirmada',210.00,3,8),   -- ID 8
('2026-04-04','2026-04-06','Confirmada',160.00,2,9),   -- ID 9
('2026-04-06','2026-04-08','Finalizada',180.00,2,10),  -- ID 10
('2026-04-08','2026-04-10','Confirmada',210.00,3,11),  -- ID 11
('2026-04-10','2026-04-11','Cancelada',190.00,2,12),   -- ID 12
('2026-04-11','2026-04-13','Confirmada',250.00,4,13),  -- ID 13
('2026-04-13','2026-04-15','Finalizada',220.00,2,14),  -- ID 14
('2026-04-15','2026-04-16','Confirmada',300.00,3,15),  -- ID 15
('2026-04-16','2026-04-17','Confirmada',270.00,2,16),  -- ID 16
('2026-04-17','2026-04-18','Finalizada',260.00,2,17),  -- ID 17
('2026-04-18','2026-04-20','Confirmada',320.00,4,18),  -- ID 18
('2026-04-20','2026-04-21','Cancelada',280.00,2,19),   -- ID 19
('2026-04-21','2026-04-23','Confirmada',350.00,3,20),  -- ID 20
('2026-04-23','2026-04-25','Confirmada',400.00,4,21),  -- ID 21
('2026-04-25','2026-04-27','Finalizada',380.00,2,22),  -- ID 22
('2026-04-27','2026-04-30','Confirmada',420.00,3,23);  -- ID 23

-- INSERTAMOS RESERVA_HAB 
INSERT INTO reserva_hab (id_res, id_hab) VALUES
(1,1),   -- Reserva 1 -> Hab 101 (Finalizada)
(2,2),   -- Reserva 2 -> Hab 102 (Finalizada)
(3,3),   -- Reserva 3 -> Hab 103 (Confirmada)
(4,4),   -- Reserva 4 -> Hab 104 (Cancelada)
(5,5),   -- Reserva 5 -> Hab 105 (Confirmada)
(6,6),   -- Reserva 6 -> Hab 106 (Confirmada)
(7,7),   -- Reserva 7 -> Hab 107 (Finalizada)
(8,8),   -- Reserva 8 -> Hab 108 (Confirmada)
(9,9),   -- Reserva 9 -> Hab 109 (Confirmada)
(10,10), -- Reserva 10 -> Hab 110 (Finalizada)
(11,11), -- Reserva 11 -> Hab 111 (Confirmada)
(12,12), -- Reserva 12 -> Hab 112 (Cancelada)
(13,13), -- Reserva 13 -> Hab 113 (Confirmada)
(14,14), -- Reserva 14 -> Hab 114 (Finalizada)
(15,15), -- Reserva 15 -> Hab 115 (Confirmada)
(16,16), -- Reserva 16 -> Hab 116 (Confirmada)
(17,17), -- Reserva 17 -> Hab 117 (Finalizada)
(18,18), -- Reserva 18 -> Hab 118 (Confirmada)
(19,19), -- Reserva 19 -> Hab 119 (Cancelada)
(20,20), -- Reserva 20 -> Hab 120 (Confirmada)
(21,21), -- Reserva 21 -> Hab 121 (Confirmada)
(22,22), -- Reserva 22 -> Hab 122 (Finalizada)
(23,23); -- Reserva 23 -> Hab 123 (Confirmada)

-- INSERTAMOS USUARIOS
INSERT INTO usuarios (usuario, password, rol) VALUES
('admin', 'admin123', 'ADMIN'),
('recep1', 'recep1234', 'RECEPCIONISTA'),
('recep2', 'recep1234', 'RECEPCIONISTA');