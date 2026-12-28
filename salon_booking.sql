--
-- PostgreSQL database dump
--

\restrict qpPbcObCY8bcQUY4ujI8n2EMUTfg3PFmaJ7dYMzhWqoeL9vjk1tRYbcNO0xdNq3

-- Dumped from database version 16.16
-- Dumped by pg_dump version 16.16

SET statement_timeout = 0;
SET lock_timeout = 0;
SET idle_in_transaction_session_timeout = 0;
SET client_encoding = 'UTF8';
SET standard_conforming_strings = on;
SELECT pg_catalog.set_config('search_path', '', false);
SET check_function_bodies = false;
SET xmloption = content;
SET client_min_messages = warning;
SET row_security = off;

--
-- Name: btree_gist; Type: EXTENSION; Schema: -; Owner: -
--

CREATE EXTENSION IF NOT EXISTS btree_gist WITH SCHEMA public;


--
-- Name: EXTENSION btree_gist; Type: COMMENT; Schema: -; Owner: 
--

COMMENT ON EXTENSION btree_gist IS 'support for indexing common datatypes in GiST';


SET default_tablespace = '';

SET default_table_access_method = heap;

--
-- Name: bookings; Type: TABLE; Schema: public; Owner: salon_user
--

CREATE TABLE public.bookings (
    id bigint NOT NULL,
    shop_id bigint NOT NULL,
    service_id bigint NOT NULL,
    service_name_snapshot character varying(150) NOT NULL,
    service_price_snapshot bigint NOT NULL,
    duration_min_snapshot integer NOT NULL,
    customer_name character varying(120) NOT NULL,
    customer_phone character varying(20) NOT NULL,
    note character varying(500),
    booking_code character varying(16) NOT NULL,
    starts_at timestamp with time zone NOT NULL,
    ends_at timestamp with time zone NOT NULL,
    status character varying(20) DEFAULT 'PENDING'::character varying NOT NULL,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    CONSTRAINT chk_bookings_duration CHECK (((duration_min_snapshot >= 5) AND (duration_min_snapshot <= 480))),
    CONSTRAINT chk_bookings_price CHECK ((service_price_snapshot >= 0)),
    CONSTRAINT chk_bookings_range CHECK ((ends_at > starts_at)),
    CONSTRAINT chk_bookings_status CHECK (((status)::text = ANY ((ARRAY['PENDING'::character varying, 'CONFIRMED'::character varying, 'REJECTED'::character varying, 'CANCELLED'::character varying, 'COMPLETED'::character varying])::text[])))
);


ALTER TABLE public.bookings OWNER TO salon_user;

--
-- Name: bookings_id_seq; Type: SEQUENCE; Schema: public; Owner: salon_user
--

CREATE SEQUENCE public.bookings_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.bookings_id_seq OWNER TO salon_user;

--
-- Name: bookings_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: salon_user
--

ALTER SEQUENCE public.bookings_id_seq OWNED BY public.bookings.id;


--
-- Name: business_hours; Type: TABLE; Schema: public; Owner: salon_user
--

CREATE TABLE public.business_hours (
    id bigint NOT NULL,
    shop_id bigint NOT NULL,
    day_of_week smallint NOT NULL,
    is_closed boolean DEFAULT false NOT NULL,
    open_time time without time zone,
    close_time time without time zone,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    CONSTRAINT chk_bh_day_of_week CHECK (((day_of_week >= 1) AND (day_of_week <= 7))),
    CONSTRAINT chk_bh_times CHECK (((is_closed = true) OR ((open_time IS NOT NULL) AND (close_time IS NOT NULL) AND (open_time < close_time))))
);


ALTER TABLE public.business_hours OWNER TO salon_user;

--
-- Name: business_hours_id_seq; Type: SEQUENCE; Schema: public; Owner: salon_user
--

CREATE SEQUENCE public.business_hours_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.business_hours_id_seq OWNER TO salon_user;

--
-- Name: business_hours_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: salon_user
--

ALTER SEQUENCE public.business_hours_id_seq OWNED BY public.business_hours.id;


--
-- Name: databasechangelog; Type: TABLE; Schema: public; Owner: salon_user
--

CREATE TABLE public.databasechangelog (
    id character varying(255) NOT NULL,
    author character varying(255) NOT NULL,
    filename character varying(255) NOT NULL,
    dateexecuted timestamp without time zone NOT NULL,
    orderexecuted integer NOT NULL,
    exectype character varying(10) NOT NULL,
    md5sum character varying(35),
    description character varying(255),
    comments character varying(255),
    tag character varying(255),
    liquibase character varying(20),
    contexts character varying(255),
    labels character varying(255),
    deployment_id character varying(10)
);


ALTER TABLE public.databasechangelog OWNER TO salon_user;

--
-- Name: databasechangeloglock; Type: TABLE; Schema: public; Owner: salon_user
--

CREATE TABLE public.databasechangeloglock (
    id integer NOT NULL,
    locked boolean NOT NULL,
    lockgranted timestamp without time zone,
    lockedby character varying(255)
);


ALTER TABLE public.databasechangeloglock OWNER TO salon_user;

--
-- Name: services; Type: TABLE; Schema: public; Owner: salon_user
--

CREATE TABLE public.services (
    id bigint NOT NULL,
    shop_id bigint NOT NULL,
    name character varying(150) NOT NULL,
    description text,
    price_vnd bigint NOT NULL,
    duration_minutes integer NOT NULL,
    is_active boolean DEFAULT true NOT NULL,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    CONSTRAINT chk_services_duration CHECK (((duration_minutes >= 5) AND (duration_minutes <= 480))),
    CONSTRAINT chk_services_price CHECK ((price_vnd >= 0))
);


ALTER TABLE public.services OWNER TO salon_user;

--
-- Name: services_id_seq; Type: SEQUENCE; Schema: public; Owner: salon_user
--

CREATE SEQUENCE public.services_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.services_id_seq OWNER TO salon_user;

--
-- Name: services_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: salon_user
--

ALTER SEQUENCE public.services_id_seq OWNED BY public.services.id;


--
-- Name: shop_days_off; Type: TABLE; Schema: public; Owner: salon_user
--

CREATE TABLE public.shop_days_off (
    id bigint NOT NULL,
    shop_id bigint NOT NULL,
    off_date date NOT NULL,
    reason character varying(200),
    created_at timestamp with time zone DEFAULT now() NOT NULL
);


ALTER TABLE public.shop_days_off OWNER TO salon_user;

--
-- Name: shop_days_off_id_seq; Type: SEQUENCE; Schema: public; Owner: salon_user
--

CREATE SEQUENCE public.shop_days_off_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.shop_days_off_id_seq OWNER TO salon_user;

--
-- Name: shop_days_off_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: salon_user
--

ALTER SEQUENCE public.shop_days_off_id_seq OWNED BY public.shop_days_off.id;


--
-- Name: shops; Type: TABLE; Schema: public; Owner: salon_user
--

CREATE TABLE public.shops (
    id bigint NOT NULL,
    owner_id bigint NOT NULL,
    name character varying(150) NOT NULL,
    slug character varying(100) NOT NULL,
    description text,
    phone character varying(20),
    address character varying(255),
    timezone character varying(50) DEFAULT 'Asia/Ho_Chi_Minh'::character varying NOT NULL,
    slot_step_min integer DEFAULT 30 NOT NULL,
    is_active boolean DEFAULT true NOT NULL,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    CONSTRAINT chk_shops_slot_step CHECK ((slot_step_min = ANY (ARRAY[15, 30, 60]))),
    CONSTRAINT chk_shops_slug CHECK (((slug)::text ~ '^[a-z0-9]+(?:-[a-z0-9]+)*$'::text))
);


ALTER TABLE public.shops OWNER TO salon_user;

--
-- Name: shops_id_seq; Type: SEQUENCE; Schema: public; Owner: salon_user
--

CREATE SEQUENCE public.shops_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.shops_id_seq OWNER TO salon_user;

--
-- Name: shops_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: salon_user
--

ALTER SEQUENCE public.shops_id_seq OWNED BY public.shops.id;


--
-- Name: users; Type: TABLE; Schema: public; Owner: salon_user
--

CREATE TABLE public.users (
    id bigint NOT NULL,
    email character varying(255) NOT NULL,
    password_hash character varying(255) NOT NULL,
    full_name character varying(120) NOT NULL,
    role character varying(30) DEFAULT 'OWNER'::character varying NOT NULL,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    CONSTRAINT chk_users_role CHECK (((role)::text = ANY ((ARRAY['OWNER'::character varying, 'ADMIN'::character varying])::text[])))
);


ALTER TABLE public.users OWNER TO salon_user;

--
-- Name: users_id_seq; Type: SEQUENCE; Schema: public; Owner: salon_user
--

CREATE SEQUENCE public.users_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.users_id_seq OWNER TO salon_user;

--
-- Name: users_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: salon_user
--

ALTER SEQUENCE public.users_id_seq OWNED BY public.users.id;


--
-- Name: bookings id; Type: DEFAULT; Schema: public; Owner: salon_user
--

ALTER TABLE ONLY public.bookings ALTER COLUMN id SET DEFAULT nextval('public.bookings_id_seq'::regclass);


--
-- Name: business_hours id; Type: DEFAULT; Schema: public; Owner: salon_user
--

ALTER TABLE ONLY public.business_hours ALTER COLUMN id SET DEFAULT nextval('public.business_hours_id_seq'::regclass);


--
-- Name: services id; Type: DEFAULT; Schema: public; Owner: salon_user
--

ALTER TABLE ONLY public.services ALTER COLUMN id SET DEFAULT nextval('public.services_id_seq'::regclass);


--
-- Name: shop_days_off id; Type: DEFAULT; Schema: public; Owner: salon_user
--

ALTER TABLE ONLY public.shop_days_off ALTER COLUMN id SET DEFAULT nextval('public.shop_days_off_id_seq'::regclass);


--
-- Name: shops id; Type: DEFAULT; Schema: public; Owner: salon_user
--

ALTER TABLE ONLY public.shops ALTER COLUMN id SET DEFAULT nextval('public.shops_id_seq'::regclass);


--
-- Name: users id; Type: DEFAULT; Schema: public; Owner: salon_user
--

ALTER TABLE ONLY public.users ALTER COLUMN id SET DEFAULT nextval('public.users_id_seq'::regclass);


--
-- Data for Name: bookings; Type: TABLE DATA; Schema: public; Owner: salon_user
--

COPY public.bookings (id, shop_id, service_id, service_name_snapshot, service_price_snapshot, duration_min_snapshot, customer_name, customer_phone, note, booking_code, starts_at, ends_at, status, created_at, updated_at) FROM stdin;
11	14	6	Nail mắt mèo	450000	45	Minh Đạt	0905548481	\N	DL-AQHXMA	2026-12-28 02:30:00+00	2026-12-28 03:15:00+00	CONFIRMED	2026-12-27 15:00:06.302157+00	2026-12-28 03:30:51.103885+00
\.


--
-- Data for Name: business_hours; Type: TABLE DATA; Schema: public; Owner: salon_user
--

COPY public.business_hours (id, shop_id, day_of_week, is_closed, open_time, close_time, created_at, updated_at) FROM stdin;
92	14	1	f	01:00:00	12:00:00	2026-12-27 14:57:43.158317+00	2026-12-27 14:57:43.158317+00
93	14	2	f	01:00:00	12:00:00	2026-12-27 14:57:43.165572+00	2026-12-27 14:57:43.165572+00
94	14	3	f	01:00:00	12:00:00	2026-12-27 14:57:43.171153+00	2026-12-27 14:57:43.171153+00
95	14	4	f	01:00:00	12:00:00	2026-12-27 14:57:43.177532+00	2026-12-27 14:57:43.177532+00
96	14	5	f	01:00:00	12:00:00	2026-12-27 14:57:43.1821+00	2026-12-27 14:57:43.1821+00
97	14	6	f	01:00:00	12:00:00	2026-12-27 14:57:43.187455+00	2026-12-27 14:57:43.187455+00
98	14	7	f	01:00:00	12:00:00	2026-12-27 14:57:43.193528+00	2026-12-27 14:57:43.193528+00
106	16	1	f	01:00:00	12:00:00	2026-12-27 15:03:41.989011+00	2026-12-27 15:03:41.989011+00
107	16	2	f	01:00:00	12:00:00	2026-12-27 15:03:41.993882+00	2026-12-27 15:03:41.993882+00
108	16	3	f	01:00:00	12:00:00	2026-12-27 15:03:41.999543+00	2026-12-27 15:03:41.999543+00
109	16	4	f	01:00:00	12:00:00	2026-12-27 15:03:42.004347+00	2026-12-27 15:03:42.004347+00
110	16	5	f	01:00:00	12:00:00	2026-12-27 15:03:42.009173+00	2026-12-27 15:03:42.009173+00
111	16	6	f	01:00:00	12:00:00	2026-12-27 15:03:42.013338+00	2026-12-27 15:03:42.013338+00
112	16	7	f	01:00:00	12:00:00	2026-12-27 15:03:42.019463+00	2026-12-27 15:03:42.019463+00
\.


--
-- Data for Name: databasechangelog; Type: TABLE DATA; Schema: public; Owner: salon_user
--

COPY public.databasechangelog (id, author, filename, dateexecuted, orderexecuted, exectype, md5sum, description, comments, tag, liquibase, contexts, labels, deployment_id) FROM stdin;
001-init	datlich	db/changelog/changes/001-init.sql	2026-12-27 06:44:24.340546	1	EXECUTED	9:4818a2a09067d2b25d363c5b0da735d2	sql		\N	4.29.2	\N	\N	8353863898
002-add-admin-role	datlich	db/changelog/changes/002-add-admin-role.sql	2026-12-27 06:44:24.362906	2	EXECUTED	9:7c1e3b23df0efedd63ce7c0403017e2c	sql		\N	4.29.2	\N	\N	8353863898
003-booking-customer-phone-index	datlich	db/changelog/changes/003-booking-customer-phone-index.sql	2026-12-28 10:19:08.563409	3	EXECUTED	9:2aadb0cc40667a0540323163538164fe	sql		\N	4.29.2	\N	\N	8427948501
\.


--
-- Data for Name: databasechangeloglock; Type: TABLE DATA; Schema: public; Owner: salon_user
--

COPY public.databasechangeloglock (id, locked, lockgranted, lockedby) FROM stdin;
1	f	\N	\N
\.


--
-- Data for Name: services; Type: TABLE DATA; Schema: public; Owner: salon_user
--

COPY public.services (id, shop_id, name, description, price_vnd, duration_minutes, is_active, created_at, updated_at) FROM stdin;
6	14	Nail mắt mèo	Đẹp	450000	45	t	2026-12-27 14:58:49.326552+00	2026-12-27 14:58:49.326552+00
8	14	Nail tráng gương	\N	650000	65	t	2026-12-27 15:20:19.666454+00	2026-12-27 15:20:19.666454+00
9	14	Vẽ móng	\N	300000	45	t	2026-12-27 15:21:16.971557+00	2026-12-27 15:21:16.971557+00
10	14	Lấy khóe	\N	750000	85	t	2026-12-27 15:21:45.145501+00	2026-12-27 15:21:45.145501+00
11	14	Cắt da	\N	50000	45	t	2026-12-27 15:21:54.153382+00	2026-12-27 15:21:54.153382+00
12	14	Bấm huyệt	\N	940000	60	t	2026-12-27 15:22:31.949806+00	2026-12-27 15:22:31.949806+00
7	14	Gội đầu	\N	65000	45	t	2026-12-27 15:19:36.678999+00	2026-12-28 03:31:46.098941+00
\.


--
-- Data for Name: shop_days_off; Type: TABLE DATA; Schema: public; Owner: salon_user
--

COPY public.shop_days_off (id, shop_id, off_date, reason, created_at) FROM stdin;
\.


--
-- Data for Name: shops; Type: TABLE DATA; Schema: public; Owner: salon_user
--

COPY public.shops (id, owner_id, name, slug, description, phone, address, timezone, slot_step_min, is_active, created_at, updated_at) FROM stdin;
14	15	Nails thư thư	nails-thu-thu	\N	0905548481	\N	Asia/Ho_Chi_Minh	30	t	2026-12-27 14:57:43.151811+00	2026-12-27 14:57:43.151811+00
16	17	Nail Bé Mỡ	nail-be-mo	\N	0979502191	\N	Asia/Ho_Chi_Minh	30	t	2026-12-27 15:03:41.980632+00	2026-12-27 15:03:41.980632+00
\.


--
-- Data for Name: users; Type: TABLE DATA; Schema: public; Owner: salon_user
--

COPY public.users (id, email, password_hash, full_name, role, created_at, updated_at) FROM stdin;
1	admin@datlich.vn	$2a$10$2PitAGZfUytrMq9wy6VXMueYqVgbYpSHbkTUjPANbD9LJMpspFgs6	Quản trị hệ thống	ADMIN	2026-12-27 06:44:28.507521+00	2026-12-27 06:44:28.507521+00
15	mdat93972@gmail.com	$2a$10$/xx04GrRZVRzQU1gxZbPz.wJkl/fZiH7d.bJ9DHbVZ22jOxiafbnq	Minh Thư	OWNER	2026-12-27 14:57:43.142589+00	2026-12-27 14:57:43.142589+00
17	tranngocminhthu1116@gmail.com	$2a$10$VtpGRMiEPbHW/MwXQMsMLeTb5us347E7AMed6yWv4LR0UcwjnmHue	Trần Ngọc Minh Thư	OWNER	2026-12-27 15:03:41.971592+00	2026-12-27 15:03:41.971592+00
\.


--
-- Name: bookings_id_seq; Type: SEQUENCE SET; Schema: public; Owner: salon_user
--

SELECT pg_catalog.setval('public.bookings_id_seq', 11, true);


--
-- Name: business_hours_id_seq; Type: SEQUENCE SET; Schema: public; Owner: salon_user
--

SELECT pg_catalog.setval('public.business_hours_id_seq', 112, true);


--
-- Name: services_id_seq; Type: SEQUENCE SET; Schema: public; Owner: salon_user
--

SELECT pg_catalog.setval('public.services_id_seq', 12, true);


--
-- Name: shop_days_off_id_seq; Type: SEQUENCE SET; Schema: public; Owner: salon_user
--

SELECT pg_catalog.setval('public.shop_days_off_id_seq', 1, false);


--
-- Name: shops_id_seq; Type: SEQUENCE SET; Schema: public; Owner: salon_user
--

SELECT pg_catalog.setval('public.shops_id_seq', 16, true);


--
-- Name: users_id_seq; Type: SEQUENCE SET; Schema: public; Owner: salon_user
--

SELECT pg_catalog.setval('public.users_id_seq', 17, true);


--
-- Name: bookings bookings_booking_code_key; Type: CONSTRAINT; Schema: public; Owner: salon_user
--

ALTER TABLE ONLY public.bookings
    ADD CONSTRAINT bookings_booking_code_key UNIQUE (booking_code);


--
-- Name: bookings bookings_pkey; Type: CONSTRAINT; Schema: public; Owner: salon_user
--

ALTER TABLE ONLY public.bookings
    ADD CONSTRAINT bookings_pkey PRIMARY KEY (id);


--
-- Name: business_hours business_hours_pkey; Type: CONSTRAINT; Schema: public; Owner: salon_user
--

ALTER TABLE ONLY public.business_hours
    ADD CONSTRAINT business_hours_pkey PRIMARY KEY (id);


--
-- Name: databasechangeloglock databasechangeloglock_pkey; Type: CONSTRAINT; Schema: public; Owner: salon_user
--

ALTER TABLE ONLY public.databasechangeloglock
    ADD CONSTRAINT databasechangeloglock_pkey PRIMARY KEY (id);


--
-- Name: bookings excl_bookings_no_overlap; Type: CONSTRAINT; Schema: public; Owner: salon_user
--

ALTER TABLE ONLY public.bookings
    ADD CONSTRAINT excl_bookings_no_overlap EXCLUDE USING gist (shop_id WITH =, tstzrange(starts_at, ends_at, '[)'::text) WITH &&) WHERE (((status)::text = ANY ((ARRAY['PENDING'::character varying, 'CONFIRMED'::character varying, 'COMPLETED'::character varying])::text[])));


--
-- Name: services services_pkey; Type: CONSTRAINT; Schema: public; Owner: salon_user
--

ALTER TABLE ONLY public.services
    ADD CONSTRAINT services_pkey PRIMARY KEY (id);


--
-- Name: shop_days_off shop_days_off_pkey; Type: CONSTRAINT; Schema: public; Owner: salon_user
--

ALTER TABLE ONLY public.shop_days_off
    ADD CONSTRAINT shop_days_off_pkey PRIMARY KEY (id);


--
-- Name: shops shops_owner_id_key; Type: CONSTRAINT; Schema: public; Owner: salon_user
--

ALTER TABLE ONLY public.shops
    ADD CONSTRAINT shops_owner_id_key UNIQUE (owner_id);


--
-- Name: shops shops_pkey; Type: CONSTRAINT; Schema: public; Owner: salon_user
--

ALTER TABLE ONLY public.shops
    ADD CONSTRAINT shops_pkey PRIMARY KEY (id);


--
-- Name: shops shops_slug_key; Type: CONSTRAINT; Schema: public; Owner: salon_user
--

ALTER TABLE ONLY public.shops
    ADD CONSTRAINT shops_slug_key UNIQUE (slug);


--
-- Name: business_hours uq_business_hours_shop_day; Type: CONSTRAINT; Schema: public; Owner: salon_user
--

ALTER TABLE ONLY public.business_hours
    ADD CONSTRAINT uq_business_hours_shop_day UNIQUE (shop_id, day_of_week);


--
-- Name: shop_days_off uq_shop_days_off_date; Type: CONSTRAINT; Schema: public; Owner: salon_user
--

ALTER TABLE ONLY public.shop_days_off
    ADD CONSTRAINT uq_shop_days_off_date UNIQUE (shop_id, off_date);


--
-- Name: users users_email_key; Type: CONSTRAINT; Schema: public; Owner: salon_user
--

ALTER TABLE ONLY public.users
    ADD CONSTRAINT users_email_key UNIQUE (email);


--
-- Name: users users_pkey; Type: CONSTRAINT; Schema: public; Owner: salon_user
--

ALTER TABLE ONLY public.users
    ADD CONSTRAINT users_pkey PRIMARY KEY (id);


--
-- Name: idx_bookings_customer_phone_starts_at; Type: INDEX; Schema: public; Owner: salon_user
--

CREATE INDEX idx_bookings_customer_phone_starts_at ON public.bookings USING btree (customer_phone, starts_at DESC);


--
-- Name: idx_bookings_shop_starts_at; Type: INDEX; Schema: public; Owner: salon_user
--

CREATE INDEX idx_bookings_shop_starts_at ON public.bookings USING btree (shop_id, starts_at);


--
-- Name: idx_bookings_shop_status; Type: INDEX; Schema: public; Owner: salon_user
--

CREATE INDEX idx_bookings_shop_status ON public.bookings USING btree (shop_id, status);


--
-- Name: idx_services_shop_active; Type: INDEX; Schema: public; Owner: salon_user
--

CREATE INDEX idx_services_shop_active ON public.services USING btree (shop_id, is_active);


--
-- Name: bookings bookings_service_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: salon_user
--

ALTER TABLE ONLY public.bookings
    ADD CONSTRAINT bookings_service_id_fkey FOREIGN KEY (service_id) REFERENCES public.services(id) ON DELETE RESTRICT;


--
-- Name: bookings bookings_shop_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: salon_user
--

ALTER TABLE ONLY public.bookings
    ADD CONSTRAINT bookings_shop_id_fkey FOREIGN KEY (shop_id) REFERENCES public.shops(id) ON DELETE CASCADE;


--
-- Name: business_hours business_hours_shop_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: salon_user
--

ALTER TABLE ONLY public.business_hours
    ADD CONSTRAINT business_hours_shop_id_fkey FOREIGN KEY (shop_id) REFERENCES public.shops(id) ON DELETE CASCADE;


--
-- Name: services services_shop_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: salon_user
--

ALTER TABLE ONLY public.services
    ADD CONSTRAINT services_shop_id_fkey FOREIGN KEY (shop_id) REFERENCES public.shops(id) ON DELETE CASCADE;


--
-- Name: shop_days_off shop_days_off_shop_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: salon_user
--

ALTER TABLE ONLY public.shop_days_off
    ADD CONSTRAINT shop_days_off_shop_id_fkey FOREIGN KEY (shop_id) REFERENCES public.shops(id) ON DELETE CASCADE;


--
-- Name: shops shops_owner_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: salon_user
--

ALTER TABLE ONLY public.shops
    ADD CONSTRAINT shops_owner_id_fkey FOREIGN KEY (owner_id) REFERENCES public.users(id) ON DELETE CASCADE;


--
-- PostgreSQL database dump complete
--

\unrestrict qpPbcObCY8bcQUY4ujI8n2EMUTfg3PFmaJ7dYMzhWqoeL9vjk1tRYbcNO0xdNq3

