--
-- PostgreSQL database dump
--

\restrict 6d5o9WhvcjoUQ3cGtwU0FS87ghlewRHnXddiIIbfHet1kcqcq1HeIF4lOdAZMXj

-- Dumped from database version 18.7
-- Dumped by pg_dump version 18.7

-- Started on 2026-12-03 15:20:40

SET statement_timeout = 0;
SET lock_timeout = 0;
SET idle_in_transaction_session_timeout = 0;
SET transaction_timeout = 0;
SET client_encoding = 'UTF8';
SET standard_conforming_strings = on;
SELECT pg_catalog.set_config('search_path', '', false);
SET check_function_bodies = false;
SET xmloption = content;
SET client_min_messages = warning;
SET row_security = off;

--
-- TOC entry 6 (class 2615 OID 16531)
-- Name: app; Type: SCHEMA; Schema: -; Owner: postgres
--

CREATE SCHEMA app;


ALTER SCHEMA app OWNER TO postgres;

SET default_tablespace = '';

SET default_table_access_method = heap;

--
-- TOC entry 220 (class 1259 OID 16532)
-- Name: audit_logs; Type: TABLE; Schema: app; Owner: postgres
--

CREATE TABLE app.audit_logs (
    id bigint NOT NULL,
    user_id bigint NOT NULL,
    merchant_id bigint,
    action character varying(100) NOT NULL,
    entity_type character varying(100) NOT NULL,
    entity_id bigint,
    old_value jsonb,
    new_value jsonb,
    ip_address inet,
    user_agent text,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL
);


ALTER TABLE app.audit_logs OWNER TO postgres;

--
-- TOC entry 221 (class 1259 OID 16543)
-- Name: audit_logs_id_seq; Type: SEQUENCE; Schema: app; Owner: postgres
--

CREATE SEQUENCE app.audit_logs_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE app.audit_logs_id_seq OWNER TO postgres;

--
-- TOC entry 5438 (class 0 OID 0)
-- Dependencies: 221
-- Name: audit_logs_id_seq; Type: SEQUENCE OWNED BY; Schema: app; Owner: postgres
--

ALTER SEQUENCE app.audit_logs_id_seq OWNED BY app.audit_logs.id;


--
-- TOC entry 222 (class 1259 OID 16544)
-- Name: billing_bill_items; Type: TABLE; Schema: app; Owner: postgres
--

CREATE TABLE app.billing_bill_items (
    id bigint NOT NULL,
    bill_id bigint NOT NULL,
    item_name character varying(200) NOT NULL,
    description text,
    quantity numeric(12,3) DEFAULT 1 NOT NULL,
    unit_price numeric(19,4) NOT NULL,
    total_amount numeric(19,4) NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT billing_bill_items_quantity_check CHECK ((quantity > (0)::numeric)),
    CONSTRAINT billing_bill_items_total_amount_check CHECK ((total_amount >= (0)::numeric)),
    CONSTRAINT billing_bill_items_unit_price_check CHECK ((unit_price >= (0)::numeric))
);


ALTER TABLE app.billing_bill_items OWNER TO postgres;

--
-- TOC entry 223 (class 1259 OID 16561)
-- Name: billing_bill_items_id_seq; Type: SEQUENCE; Schema: app; Owner: postgres
--

CREATE SEQUENCE app.billing_bill_items_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE app.billing_bill_items_id_seq OWNER TO postgres;

--
-- TOC entry 5439 (class 0 OID 0)
-- Dependencies: 223
-- Name: billing_bill_items_id_seq; Type: SEQUENCE OWNED BY; Schema: app; Owner: postgres
--

ALTER SEQUENCE app.billing_bill_items_id_seq OWNED BY app.billing_bill_items.id;


--
-- TOC entry 224 (class 1259 OID 16562)
-- Name: billing_bill_payments; Type: TABLE; Schema: app; Owner: postgres
--

CREATE TABLE app.billing_bill_payments (
    id bigint NOT NULL,
    bill_id bigint NOT NULL,
    merchant_account_id bigint,
    amount numeric(19,4) NOT NULL,
    payment_method character varying(30) NOT NULL,
    wallet_transaction_id bigint,
    merchant_wallet_transaction_id bigint,
    recorded_by_user_id bigint NOT NULL,
    reference_number character varying(150),
    notes text,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT billing_bill_payments_amount_check CHECK ((amount > (0)::numeric))
);


ALTER TABLE app.billing_bill_payments OWNER TO postgres;

--
-- TOC entry 225 (class 1259 OID 16575)
-- Name: billing_bill_payments_id_seq; Type: SEQUENCE; Schema: app; Owner: postgres
--

CREATE SEQUENCE app.billing_bill_payments_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE app.billing_bill_payments_id_seq OWNER TO postgres;

--
-- TOC entry 5440 (class 0 OID 0)
-- Dependencies: 225
-- Name: billing_bill_payments_id_seq; Type: SEQUENCE OWNED BY; Schema: app; Owner: postgres
--

ALTER SEQUENCE app.billing_bill_payments_id_seq OWNED BY app.billing_bill_payments.id;


--
-- TOC entry 226 (class 1259 OID 16576)
-- Name: billing_bills; Type: TABLE; Schema: app; Owner: postgres
--

CREATE TABLE app.billing_bills (
    id bigint NOT NULL,
    merchant_id bigint NOT NULL,
    customer_family_id bigint NOT NULL,
    merchant_account_id bigint,
    bill_number character varying(50) NOT NULL,
    total_amount numeric(19,4) NOT NULL,
    paid_amount numeric(19,4) DEFAULT 0 NOT NULL,
    remaining_amount numeric(19,4) NOT NULL,
    status character varying(30) DEFAULT 'PENDING'::character varying NOT NULL,
    description text,
    due_date date,
    loyalty_processed boolean DEFAULT false NOT NULL,
    created_by_user_id bigint NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT billing_bills_check CHECK ((paid_amount <= total_amount)),
    CONSTRAINT billing_bills_paid_amount_check CHECK ((paid_amount >= (0)::numeric)),
    CONSTRAINT billing_bills_remaining_amount_check CHECK ((remaining_amount >= (0)::numeric)),
    CONSTRAINT billing_bills_total_amount_check CHECK ((total_amount > (0)::numeric))
);


ALTER TABLE app.billing_bills OWNER TO postgres;

--
-- TOC entry 227 (class 1259 OID 16602)
-- Name: billing_bills_id_seq; Type: SEQUENCE; Schema: app; Owner: postgres
--

CREATE SEQUENCE app.billing_bills_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE app.billing_bills_id_seq OWNER TO postgres;

--
-- TOC entry 5441 (class 0 OID 0)
-- Dependencies: 227
-- Name: billing_bills_id_seq; Type: SEQUENCE OWNED BY; Schema: app; Owner: postgres
--

ALTER SEQUENCE app.billing_bills_id_seq OWNED BY app.billing_bills.id;


--
-- TOC entry 228 (class 1259 OID 16603)
-- Name: customer_families; Type: TABLE; Schema: app; Owner: postgres
--

CREATE TABLE app.customer_families (
    id bigint NOT NULL,
    name character varying(150) NOT NULL,
    owner_user_id bigint NOT NULL,
    status character varying(30) DEFAULT 'ACTIVE'::character varying NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL
);


ALTER TABLE app.customer_families OWNER TO postgres;

--
-- TOC entry 229 (class 1259 OID 16615)
-- Name: customer_families_id_seq; Type: SEQUENCE; Schema: app; Owner: postgres
--

CREATE SEQUENCE app.customer_families_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE app.customer_families_id_seq OWNER TO postgres;

--
-- TOC entry 5442 (class 0 OID 0)
-- Dependencies: 229
-- Name: customer_families_id_seq; Type: SEQUENCE OWNED BY; Schema: app; Owner: postgres
--

ALTER SEQUENCE app.customer_families_id_seq OWNED BY app.customer_families.id;


--
-- TOC entry 230 (class 1259 OID 16616)
-- Name: customer_family_invitations; Type: TABLE; Schema: app; Owner: postgres
--

CREATE TABLE app.customer_family_invitations (
    id bigint NOT NULL,
    customer_family_id bigint NOT NULL,
    invited_by_user_id bigint NOT NULL,
    mobile_number character varying(20) NOT NULL,
    invited_user_id bigint,
    relationship character varying(50) DEFAULT 'family'::character varying NOT NULL,
    status character varying(30) DEFAULT 'PENDING'::character varying NOT NULL,
    expires_at timestamp with time zone NOT NULL,
    accepted_at timestamp with time zone,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL
);


ALTER TABLE app.customer_family_invitations OWNER TO postgres;

CREATE TABLE app.customer_family_invitation_wallet_permissions (
    invitation_id bigint NOT NULL,
    wallet_account_id bigint NOT NULL,
    CONSTRAINT customer_family_invitation_wallet_permissions_pkey
        PRIMARY KEY (invitation_id, wallet_account_id)
);

ALTER TABLE app.customer_family_invitation_wallet_permissions OWNER TO postgres;

--
-- TOC entry 231 (class 1259 OID 16628)
-- Name: customer_family_invitations_id_seq; Type: SEQUENCE; Schema: app; Owner: postgres
--

CREATE SEQUENCE app.customer_family_invitations_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE app.customer_family_invitations_id_seq OWNER TO postgres;

--
-- TOC entry 5443 (class 0 OID 0)
-- Dependencies: 231
-- Name: customer_family_invitations_id_seq; Type: SEQUENCE OWNED BY; Schema: app; Owner: postgres
--

ALTER SEQUENCE app.customer_family_invitations_id_seq OWNED BY app.customer_family_invitations.id;


--
-- TOC entry 232 (class 1259 OID 16629)
-- Name: customer_family_members; Type: TABLE; Schema: app; Owner: postgres
--

CREATE TABLE app.customer_family_members (
    id bigint NOT NULL,
    customer_family_id bigint NOT NULL,
    user_id bigint NOT NULL,
    relationship character varying(50),
    role character varying(30) DEFAULT 'MEMBER'::character varying NOT NULL,
    status character varying(30) DEFAULT 'ACTIVE'::character varying NOT NULL,
    joined_at timestamp with time zone,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL
);


ALTER TABLE app.customer_family_members OWNER TO postgres;

--
-- TOC entry 233 (class 1259 OID 16643)
-- Name: customer_family_members_id_seq; Type: SEQUENCE; Schema: app; Owner: postgres
--

CREATE SEQUENCE app.customer_family_members_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE app.customer_family_members_id_seq OWNER TO postgres;

--
-- TOC entry 5444 (class 0 OID 0)
-- Dependencies: 233
-- Name: customer_family_members_id_seq; Type: SEQUENCE OWNED BY; Schema: app; Owner: postgres
--

ALTER SEQUENCE app.customer_family_members_id_seq OWNED BY app.customer_family_members.id;

--
-- Name: customer_family_member_wallet_permissions; Type: TABLE; Schema: app; Owner: postgres
--

CREATE TABLE app.customer_family_member_wallet_permissions (
    id bigint NOT NULL,
    family_member_id bigint NOT NULL,
    wallet_account_id bigint NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL
);


ALTER TABLE app.customer_family_member_wallet_permissions OWNER TO postgres;

CREATE SEQUENCE app.customer_family_member_wallet_permissions_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE app.customer_family_member_wallet_permissions_id_seq OWNER TO postgres;
ALTER SEQUENCE app.customer_family_member_wallet_permissions_id_seq
    OWNED BY app.customer_family_member_wallet_permissions.id;


--
-- TOC entry 234 (class 1259 OID 16644)
-- Name: customer_family_merchants; Type: TABLE; Schema: app; Owner: postgres
--

CREATE TABLE app.customer_family_merchants (
    id bigint NOT NULL,
    customer_family_id bigint NOT NULL,
    merchant_id bigint NOT NULL,
    status character varying(30) DEFAULT 'ACTIVE'::character varying NOT NULL,
    joined_at timestamp with time zone,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL
);


ALTER TABLE app.customer_family_merchants OWNER TO postgres;

--
-- TOC entry 235 (class 1259 OID 16656)
-- Name: customer_family_merchants_id_seq; Type: SEQUENCE; Schema: app; Owner: postgres
--

CREATE SEQUENCE app.customer_family_merchants_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE app.customer_family_merchants_id_seq OWNER TO postgres;

--
-- TOC entry 5445 (class 0 OID 0)
-- Dependencies: 235
-- Name: customer_family_merchants_id_seq; Type: SEQUENCE OWNED BY; Schema: app; Owner: postgres
--

ALTER SEQUENCE app.customer_family_merchants_id_seq OWNED BY app.customer_family_merchants.id;


--
-- TOC entry 236 (class 1259 OID 16657)
-- Name: customer_merchant_customers; Type: TABLE; Schema: app; Owner: postgres
--

CREATE TABLE app.customer_merchant_customers (
    id bigint NOT NULL,
    merchant_id bigint NOT NULL,
    user_id bigint NOT NULL,
    status character varying(30) DEFAULT 'ACTIVE'::character varying NOT NULL,
    joined_at timestamp with time zone,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL
);


ALTER TABLE app.customer_merchant_customers OWNER TO postgres;

--
-- TOC entry 237 (class 1259 OID 16669)
-- Name: customer_merchant_customers_id_seq; Type: SEQUENCE; Schema: app; Owner: postgres
--

CREATE SEQUENCE app.customer_merchant_customers_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE app.customer_merchant_customers_id_seq OWNER TO postgres;

--
-- TOC entry 5446 (class 0 OID 0)
-- Dependencies: 237
-- Name: customer_merchant_customers_id_seq; Type: SEQUENCE OWNED BY; Schema: app; Owner: postgres
--

ALTER SEQUENCE app.customer_merchant_customers_id_seq OWNED BY app.customer_merchant_customers.id;


--
-- TOC entry 238 (class 1259 OID 16670)
-- Name: customer_wallet_accounts; Type: TABLE; Schema: app; Owner: postgres
--

CREATE TABLE app.customer_wallet_accounts (
    id bigint CONSTRAINT wallet_merchant_accounts_id_not_null NOT NULL,
    customer_id bigint CONSTRAINT wallet_merchant_accounts_customer_family_id_not_null NOT NULL,
    merchant_id bigint CONSTRAINT wallet_merchant_accounts_merchant_id_not_null NOT NULL,
    account_type character varying(30) DEFAULT 'PREPAID'::character varying CONSTRAINT wallet_merchant_accounts_account_type_not_null NOT NULL,
    balance numeric(19,4) DEFAULT 0 CONSTRAINT wallet_merchant_accounts_balance_not_null NOT NULL,
    currency character(3) DEFAULT 'INR'::bpchar CONSTRAINT wallet_merchant_accounts_currency_not_null NOT NULL,
    status character varying(30) DEFAULT 'ACTIVE'::character varying CONSTRAINT wallet_merchant_accounts_status_not_null NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP CONSTRAINT wallet_merchant_accounts_created_at_not_null NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP CONSTRAINT wallet_merchant_accounts_updated_at_not_null NOT NULL,
    CONSTRAINT wallet_merchant_accounts_balance_check CHECK ((balance >= (0)::numeric))
);


ALTER TABLE app.customer_wallet_accounts OWNER TO postgres;

--
-- TOC entry 239 (class 1259 OID 16689)
-- Name: customer_wallet_transactions; Type: TABLE; Schema: app; Owner: postgres
--

CREATE TABLE app.customer_wallet_transactions (
    id bigint CONSTRAINT wallet_transactions_id_not_null NOT NULL,
    merchant_account_id bigint CONSTRAINT wallet_transactions_merchant_account_id_not_null NOT NULL,
    transaction_number character varying(100) CONSTRAINT wallet_transactions_transaction_number_not_null NOT NULL,
    transaction_type character varying(50) CONSTRAINT wallet_transactions_transaction_type_not_null NOT NULL,
    status character varying(30) DEFAULT 'SUCCESS'::character varying NOT NULL,
    amount numeric(19,4) CONSTRAINT wallet_transactions_amount_not_null NOT NULL,
    idempotency_key uuid,
    balance_before numeric(19,4) CONSTRAINT wallet_transactions_balance_before_not_null NOT NULL,
    balance_after numeric(19,4) CONSTRAINT wallet_transactions_balance_after_not_null NOT NULL,
    performed_by_user_id bigint CONSTRAINT wallet_transactions_performed_by_user_id_not_null NOT NULL,
    staff_id bigint,
    reference_type character varying(50),
    reference_id bigint,
    transaction_reference_number character varying(100),
    expires_at timestamp with time zone,
    description text,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP CONSTRAINT wallet_transactions_created_at_not_null NOT NULL,
    CONSTRAINT wallet_transactions_amount_check CHECK ((amount > (0)::numeric)),
    CONSTRAINT wallet_transactions_check CHECK (((balance_before >= (0)::numeric) AND (balance_after >= (0)::numeric)))
);


ALTER TABLE app.customer_wallet_transactions OWNER TO postgres;

--
-- TOC entry 240 (class 1259 OID 16706)
-- Name: customers; Type: TABLE; Schema: app; Owner: postgres
--

CREATE TABLE app.customers (
    id bigint NOT NULL,
    user_id bigint NOT NULL,
    name character varying(150) NOT NULL,
    status character varying(30) DEFAULT 'ACTIVE'::character varying NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    area character varying(150),
    pincode character varying(10),
    customer_code character varying(20) NOT NULL,
    dob character varying(10),
    gender character varying(7),
    qr_code_path character varying(500)
);


ALTER TABLE app.customers OWNER TO postgres;

--
-- TOC entry 241 (class 1259 OID 16719)
-- Name: customers_id_seq; Type: SEQUENCE; Schema: app; Owner: postgres
--

CREATE SEQUENCE app.customers_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE app.customers_id_seq OWNER TO postgres;

--
-- TOC entry 5447 (class 0 OID 0)
-- Dependencies: 241
-- Name: customers_id_seq; Type: SEQUENCE OWNED BY; Schema: app; Owner: postgres
--

ALTER SEQUENCE app.customers_id_seq OWNED BY app.customers.id;


--
-- TOC entry 242 (class 1259 OID 16720)
-- Name: identity_otp_verifications; Type: TABLE; Schema: app; Owner: postgres
--

CREATE TABLE app.identity_otp_verifications (
    id bigint NOT NULL,
    mobile_number character varying(20) NOT NULL,
    otp_hash character varying(255) NOT NULL,
    purpose character varying(50) NOT NULL,
    expires_at timestamp with time zone NOT NULL,
    verified_at timestamp with time zone,
    attempt_count integer DEFAULT 0 NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL
);


ALTER TABLE app.identity_otp_verifications OWNER TO postgres;

--
-- TOC entry 243 (class 1259 OID 16732)
-- Name: identity_otp_verifications_id_seq; Type: SEQUENCE; Schema: app; Owner: postgres
--

CREATE SEQUENCE app.identity_otp_verifications_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE app.identity_otp_verifications_id_seq OWNER TO postgres;

--
-- TOC entry 5448 (class 0 OID 0)
-- Dependencies: 243
-- Name: identity_otp_verifications_id_seq; Type: SEQUENCE OWNED BY; Schema: app; Owner: postgres
--

ALTER SEQUENCE app.identity_otp_verifications_id_seq OWNED BY app.identity_otp_verifications.id;


--
-- TOC entry 244 (class 1259 OID 16733)
-- Name: identity_permissions; Type: TABLE; Schema: app; Owner: postgres
--

CREATE TABLE app.identity_permissions (
    id bigint NOT NULL,
    code character varying(100) NOT NULL,
    name character varying(150) NOT NULL,
    description text,
    module character varying(100) NOT NULL,
    status character varying(30) DEFAULT 'ACTIVE'::character varying NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL
);


ALTER TABLE app.identity_permissions OWNER TO postgres;

--
-- TOC entry 245 (class 1259 OID 16748)
-- Name: identity_permissions_id_seq; Type: SEQUENCE; Schema: app; Owner: postgres
--

CREATE SEQUENCE app.identity_permissions_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE app.identity_permissions_id_seq OWNER TO postgres;

--
-- TOC entry 5449 (class 0 OID 0)
-- Dependencies: 245
-- Name: identity_permissions_id_seq; Type: SEQUENCE OWNED BY; Schema: app; Owner: postgres
--

ALTER SEQUENCE app.identity_permissions_id_seq OWNED BY app.identity_permissions.id;


--
-- TOC entry 246 (class 1259 OID 16749)
-- Name: identity_role_permissions; Type: TABLE; Schema: app; Owner: postgres
--

CREATE TABLE app.identity_role_permissions (
    role_id bigint NOT NULL,
    permission_id bigint NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL
);


ALTER TABLE app.identity_role_permissions OWNER TO postgres;

--
-- TOC entry 247 (class 1259 OID 16756)
-- Name: identity_roles; Type: TABLE; Schema: app; Owner: postgres
--

CREATE TABLE app.identity_roles (
    id bigint NOT NULL,
    code character varying(50) NOT NULL,
    name character varying(100) NOT NULL,
    description text,
    status character varying(30) DEFAULT 'ACTIVE'::character varying NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL
);


ALTER TABLE app.identity_roles OWNER TO postgres;

--
-- TOC entry 248 (class 1259 OID 16770)
-- Name: identity_roles_id_seq; Type: SEQUENCE; Schema: app; Owner: postgres
--

CREATE SEQUENCE app.identity_roles_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE app.identity_roles_id_seq OWNER TO postgres;

--
-- TOC entry 5450 (class 0 OID 0)
-- Dependencies: 248
-- Name: identity_roles_id_seq; Type: SEQUENCE OWNED BY; Schema: app; Owner: postgres
--

ALTER SEQUENCE app.identity_roles_id_seq OWNED BY app.identity_roles.id;


--
-- TOC entry 249 (class 1259 OID 16771)
-- Name: identity_user_roles; Type: TABLE; Schema: app; Owner: postgres
--

CREATE TABLE app.identity_user_roles (
    user_id bigint NOT NULL,
    role_id bigint NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL
);


ALTER TABLE app.identity_user_roles OWNER TO postgres;

--
-- TOC entry 250 (class 1259 OID 16778)
-- Name: identity_users; Type: TABLE; Schema: app; Owner: postgres
--

CREATE TABLE app.identity_users (
    id bigint NOT NULL,
    mobile_number character varying(20) NOT NULL,
    email character varying(255),
    password_hash character varying(255),
    first_name character varying(100) NOT NULL,
    last_name character varying(100),
    profile_image_url text,
    status character varying(30) DEFAULT 'ACTIVE'::character varying NOT NULL,
    last_login_at timestamp with time zone,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    type character varying(30)
);


ALTER TABLE app.identity_users OWNER TO postgres;

--
-- TOC entry 251 (class 1259 OID 16792)
-- Name: identity_users_id_seq; Type: SEQUENCE; Schema: app; Owner: postgres
--

CREATE SEQUENCE app.identity_users_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE app.identity_users_id_seq OWNER TO postgres;

--
-- TOC entry 5451 (class 0 OID 0)
-- Dependencies: 251
-- Name: identity_users_id_seq; Type: SEQUENCE OWNED BY; Schema: app; Owner: postgres
--

ALTER SEQUENCE app.identity_users_id_seq OWNED BY app.identity_users.id;


--
-- TOC entry 252 (class 1259 OID 16793)
-- Name: loyalty_accounts; Type: TABLE; Schema: app; Owner: postgres
--

CREATE TABLE app.loyalty_accounts (
    id bigint NOT NULL,
    loyalty_program_id bigint NOT NULL,
    customer_family_id bigint NOT NULL,
    merchant_id bigint NOT NULL,
    current_value numeric(19,4) DEFAULT 0 NOT NULL,
    current_points numeric(19,4) DEFAULT 0 NOT NULL,
    status character varying(30) DEFAULT 'ACTIVE'::character varying NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT loyalty_accounts_current_points_check CHECK ((current_points >= (0)::numeric)),
    CONSTRAINT loyalty_accounts_current_value_check CHECK ((current_value >= (0)::numeric))
);


ALTER TABLE app.loyalty_accounts OWNER TO postgres;

--
-- TOC entry 253 (class 1259 OID 16812)
-- Name: loyalty_accounts_id_seq; Type: SEQUENCE; Schema: app; Owner: postgres
--

CREATE SEQUENCE app.loyalty_accounts_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE app.loyalty_accounts_id_seq OWNER TO postgres;

--
-- TOC entry 5452 (class 0 OID 0)
-- Dependencies: 253
-- Name: loyalty_accounts_id_seq; Type: SEQUENCE OWNED BY; Schema: app; Owner: postgres
--

ALTER SEQUENCE app.loyalty_accounts_id_seq OWNED BY app.loyalty_accounts.id;


--
-- TOC entry 254 (class 1259 OID 16813)
-- Name: loyalty_programs; Type: TABLE; Schema: app; Owner: postgres
--

CREATE TABLE app.loyalty_programs (
    id bigint NOT NULL,
    merchant_id bigint NOT NULL,
    name character varying(150) NOT NULL,
    program_type character varying(30) NOT NULL,
    target_value numeric(19,4) NOT NULL,
    points_per_unit numeric(19,4),
    reward_type character varying(30) NOT NULL,
    reward_value numeric(19,4),
    description text,
    status character varying(30) DEFAULT 'ACTIVE'::character varying NOT NULL,
    start_date date,
    end_date date,
    created_by_user_id bigint NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT loyalty_programs_target_value_check CHECK ((target_value > (0)::numeric))
);


ALTER TABLE app.loyalty_programs OWNER TO postgres;

--
-- TOC entry 255 (class 1259 OID 16832)
-- Name: loyalty_programs_id_seq; Type: SEQUENCE; Schema: app; Owner: postgres
--

CREATE SEQUENCE app.loyalty_programs_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE app.loyalty_programs_id_seq OWNER TO postgres;

--
-- TOC entry 5453 (class 0 OID 0)
-- Dependencies: 255
-- Name: loyalty_programs_id_seq; Type: SEQUENCE OWNED BY; Schema: app; Owner: postgres
--

ALTER SEQUENCE app.loyalty_programs_id_seq OWNED BY app.loyalty_programs.id;


--
-- TOC entry 256 (class 1259 OID 16833)
-- Name: loyalty_redemptions; Type: TABLE; Schema: app; Owner: postgres
--

CREATE TABLE app.loyalty_redemptions (
    id bigint NOT NULL,
    loyalty_account_id bigint NOT NULL,
    reward_id bigint NOT NULL,
    bill_id bigint,
    redeemed_by_user_id bigint NOT NULL,
    reward_value numeric(19,4),
    status character varying(30) DEFAULT 'REDEEMED'::character varying NOT NULL,
    redeemed_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    notes text,
    CONSTRAINT loyalty_redemptions_reward_value_check CHECK (((reward_value IS NULL) OR (reward_value >= (0)::numeric)))
);


ALTER TABLE app.loyalty_redemptions OWNER TO postgres;

--
-- TOC entry 257 (class 1259 OID 16847)
-- Name: loyalty_redemptions_id_seq; Type: SEQUENCE; Schema: app; Owner: postgres
--

CREATE SEQUENCE app.loyalty_redemptions_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE app.loyalty_redemptions_id_seq OWNER TO postgres;

--
-- TOC entry 5454 (class 0 OID 0)
-- Dependencies: 257
-- Name: loyalty_redemptions_id_seq; Type: SEQUENCE OWNED BY; Schema: app; Owner: postgres
--

ALTER SEQUENCE app.loyalty_redemptions_id_seq OWNED BY app.loyalty_redemptions.id;


--
-- TOC entry 258 (class 1259 OID 16848)
-- Name: loyalty_rewards; Type: TABLE; Schema: app; Owner: postgres
--

CREATE TABLE app.loyalty_rewards (
    id bigint NOT NULL,
    loyalty_program_id bigint NOT NULL,
    name character varying(150) NOT NULL,
    reward_type character varying(30) NOT NULL,
    reward_value numeric(19,4),
    description text,
    validity_days integer,
    status character varying(30) DEFAULT 'ACTIVE'::character varying NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT loyalty_rewards_validity_days_check CHECK (((validity_days IS NULL) OR (validity_days > 0)))
);


ALTER TABLE app.loyalty_rewards OWNER TO postgres;

--
-- TOC entry 259 (class 1259 OID 16864)
-- Name: loyalty_rewards_id_seq; Type: SEQUENCE; Schema: app; Owner: postgres
--

CREATE SEQUENCE app.loyalty_rewards_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE app.loyalty_rewards_id_seq OWNER TO postgres;

--
-- TOC entry 5455 (class 0 OID 0)
-- Dependencies: 259
-- Name: loyalty_rewards_id_seq; Type: SEQUENCE OWNED BY; Schema: app; Owner: postgres
--

ALTER SEQUENCE app.loyalty_rewards_id_seq OWNED BY app.loyalty_rewards.id;


--
-- TOC entry 260 (class 1259 OID 16865)
-- Name: loyalty_transactions; Type: TABLE; Schema: app; Owner: postgres
--

CREATE TABLE app.loyalty_transactions (
    id bigint NOT NULL,
    loyalty_account_id bigint NOT NULL,
    transaction_type character varying(50) NOT NULL,
    value numeric(19,4) DEFAULT 0 NOT NULL,
    points numeric(19,4) DEFAULT 0 NOT NULL,
    reference_type character varying(50),
    reference_id bigint,
    transaction_reference_number character varying(100),
    expires_at timestamp with time zone,
    description text,
    created_by_user_id bigint,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT loyalty_transactions_points_check CHECK ((points >= (0)::numeric)),
    CONSTRAINT loyalty_transactions_value_check CHECK ((value >= (0)::numeric))
);


ALTER TABLE app.loyalty_transactions OWNER TO postgres;

--
-- TOC entry 261 (class 1259 OID 16881)
-- Name: loyalty_transactions_id_seq; Type: SEQUENCE; Schema: app; Owner: postgres
--

CREATE SEQUENCE app.loyalty_transactions_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE app.loyalty_transactions_id_seq OWNER TO postgres;

--
-- TOC entry 5456 (class 0 OID 0)
-- Dependencies: 261
-- Name: loyalty_transactions_id_seq; Type: SEQUENCE OWNED BY; Schema: app; Owner: postgres
--

ALTER SEQUENCE app.loyalty_transactions_id_seq OWNED BY app.loyalty_transactions.id;


--
-- TOC entry 262 (class 1259 OID 16882)
-- Name: merchant_addresses; Type: TABLE; Schema: app; Owner: postgres
--

CREATE TABLE app.merchant_addresses (
    id bigint NOT NULL,
    merchant_id bigint NOT NULL,
    address_line1 character varying(255) NOT NULL,
    address_line2 character varying(255),
    city character varying(100) NOT NULL,
    state character varying(100) NOT NULL,
    pincode character varying(20) NOT NULL,
    latitude numeric(10,7),
    longitude numeric(10,7),
    is_primary boolean DEFAULT true NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL
);


ALTER TABLE app.merchant_addresses OWNER TO postgres;

--
-- TOC entry 263 (class 1259 OID 16899)
-- Name: merchant_addresses_id_seq; Type: SEQUENCE; Schema: app; Owner: postgres
--

CREATE SEQUENCE app.merchant_addresses_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE app.merchant_addresses_id_seq OWNER TO postgres;

--
-- TOC entry 5457 (class 0 OID 0)
-- Dependencies: 263
-- Name: merchant_addresses_id_seq; Type: SEQUENCE OWNED BY; Schema: app; Owner: postgres
--

ALTER SEQUENCE app.merchant_addresses_id_seq OWNED BY app.merchant_addresses.id;


--
-- TOC entry 264 (class 1259 OID 16900)
-- Name: merchant_business_hours; Type: TABLE; Schema: app; Owner: postgres
--

CREATE TABLE app.merchant_business_hours (
    id bigint NOT NULL,
    merchant_id bigint NOT NULL,
    day_of_week smallint NOT NULL,
    open_time time without time zone,
    close_time time without time zone,
    is_closed boolean DEFAULT false NOT NULL,
    CONSTRAINT merchant_business_hours_day_of_week_check CHECK (((day_of_week >= 0) AND (day_of_week <= 6)))
);


ALTER TABLE app.merchant_business_hours OWNER TO postgres;

--
-- TOC entry 265 (class 1259 OID 16909)
-- Name: merchant_business_hours_id_seq; Type: SEQUENCE; Schema: app; Owner: postgres
--

CREATE SEQUENCE app.merchant_business_hours_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE app.merchant_business_hours_id_seq OWNER TO postgres;

--
-- TOC entry 5458 (class 0 OID 0)
-- Dependencies: 265
-- Name: merchant_business_hours_id_seq; Type: SEQUENCE OWNED BY; Schema: app; Owner: postgres
--

ALTER SEQUENCE app.merchant_business_hours_id_seq OWNED BY app.merchant_business_hours.id;


--
-- TOC entry 266 (class 1259 OID 16910)
-- Name: merchant_categories; Type: TABLE; Schema: app; Owner: postgres
--

CREATE TABLE app.merchant_categories (
    id bigint NOT NULL,
    code character varying(50) NOT NULL,
    name character varying(100) NOT NULL,
    description text,
    status character varying(30) DEFAULT 'ACTIVE'::character varying NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL
);


ALTER TABLE app.merchant_categories OWNER TO postgres;

--
-- TOC entry 267 (class 1259 OID 16924)
-- Name: merchant_categories_id_seq; Type: SEQUENCE; Schema: app; Owner: postgres
--

CREATE SEQUENCE app.merchant_categories_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE app.merchant_categories_id_seq OWNER TO postgres;

--
-- TOC entry 5459 (class 0 OID 0)
-- Dependencies: 267
-- Name: merchant_categories_id_seq; Type: SEQUENCE OWNED BY; Schema: app; Owner: postgres
--

ALTER SEQUENCE app.merchant_categories_id_seq OWNED BY app.merchant_categories.id;


--
-- TOC entry 268 (class 1259 OID 16925)
-- Name: merchant_offers; Type: TABLE; Schema: app; Owner: postgres
--

CREATE TABLE app.merchant_offers (
    id bigint NOT NULL,
    merchant_id bigint NOT NULL,
    title character varying(150) NOT NULL,
    description text,
    service_name character varying(150),
    offer_type character varying(30) NOT NULL,
    discount_value numeric(19,4),
    minimum_purchase_amount numeric(19,4),
    maximum_discount_amount numeric(19,4),
    buy_quantity integer,
    get_quantity integer,
    image_url text,
    start_date timestamp with time zone,
    end_date timestamp with time zone,
    terms_conditions text,
    status character varying(30) DEFAULT 'ACTIVE'::character varying NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT merchant_offers_status_check CHECK (((status)::text = ANY (ARRAY[('DRAFT'::character varying)::text, ('ACTIVE'::character varying)::text, ('INACTIVE'::character varying)::text]))),
    CONSTRAINT merchant_offers_type_check CHECK (((offer_type)::text = ANY (ARRAY[('PERCENTAGE'::character varying)::text, ('FLAT'::character varying)::text, ('BUY_X_GET_Y'::character varying)::text])))
);


ALTER TABLE app.merchant_offers OWNER TO postgres;

--
-- TOC entry 269 (class 1259 OID 16942)
-- Name: merchant_offers_id_seq; Type: SEQUENCE; Schema: app; Owner: postgres
--

ALTER TABLE app.merchant_offers ALTER COLUMN id ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME app.merchant_offers_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- TOC entry 270 (class 1259 OID 16943)
-- Name: merchant_services; Type: TABLE; Schema: app; Owner: postgres
--

CREATE TABLE app.merchant_services (
    id bigint NOT NULL,
    merchant_id bigint NOT NULL,
    service_name character varying(150) NOT NULL,
    description text,
    price numeric(19,4),
    image_url text,
    status character varying(30) DEFAULT 'ACTIVE'::character varying NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL
);


ALTER TABLE app.merchant_services OWNER TO postgres;

--
-- TOC entry 271 (class 1259 OID 16957)
-- Name: merchant_services_id_seq; Type: SEQUENCE; Schema: app; Owner: postgres
--

ALTER TABLE app.merchant_services ALTER COLUMN id ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME app.merchant_services_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- TOC entry 272 (class 1259 OID 16958)
-- Name: merchant_staff; Type: TABLE; Schema: app; Owner: postgres
--

CREATE TABLE app.merchant_staff (
    id bigint NOT NULL,
    merchant_id bigint NOT NULL,
    user_id bigint NOT NULL,
    role character varying(30) DEFAULT 'STAFF'::character varying NOT NULL,
    status character varying(30) DEFAULT 'ACTIVE'::character varying NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL
);


ALTER TABLE app.merchant_staff OWNER TO postgres;

--
-- TOC entry 273 (class 1259 OID 16972)
-- Name: merchant_staff_id_seq; Type: SEQUENCE; Schema: app; Owner: postgres
--

CREATE SEQUENCE app.merchant_staff_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE app.merchant_staff_id_seq OWNER TO postgres;

--
-- TOC entry 5460 (class 0 OID 0)
-- Dependencies: 273
-- Name: merchant_staff_id_seq; Type: SEQUENCE OWNED BY; Schema: app; Owner: postgres
--

ALTER SEQUENCE app.merchant_staff_id_seq OWNED BY app.merchant_staff.id;


--
-- TOC entry 274 (class 1259 OID 16973)
-- Name: merchant_wallet_transactions; Type: TABLE; Schema: app; Owner: postgres
--

CREATE TABLE app.merchant_wallet_transactions (
    id bigint NOT NULL,
    merchant_wallet_id bigint NOT NULL,
    transaction_number character varying(100) NOT NULL,
    transaction_type character varying(30) NOT NULL,
    status character varying(30) DEFAULT 'SUCCESS'::character varying NOT NULL,
    payment_method character varying(30) NOT NULL,
    amount numeric(19,4) NOT NULL,
    idempotency_key uuid,
    reference_type character varying(50),
    reference_id bigint,
    performed_by_user_id bigint NOT NULL,
    staff_id bigint,
    description text,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    balance_before numeric(19,4),
    balance_after numeric(19,4),
    CONSTRAINT merchant_wallet_transactions_amount_check CHECK ((amount > (0)::numeric)),
    CONSTRAINT merchant_wallet_transactions_balance_before_check CHECK (((balance_before IS NULL) OR (balance_before >= (0)::numeric))),
    CONSTRAINT merchant_wallet_transactions_balance_after_check CHECK (((balance_after IS NULL) OR (balance_after >= (0)::numeric)))
);


ALTER TABLE app.merchant_wallet_transactions OWNER TO postgres;

--
-- TOC entry 275 (class 1259 OID 16988)
-- Name: merchant_wallet_transactions_id_seq; Type: SEQUENCE; Schema: app; Owner: postgres
--

CREATE SEQUENCE app.merchant_wallet_transactions_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE app.merchant_wallet_transactions_id_seq OWNER TO postgres;

--
-- TOC entry 5461 (class 0 OID 0)
-- Dependencies: 275
-- Name: merchant_wallet_transactions_id_seq; Type: SEQUENCE OWNED BY; Schema: app; Owner: postgres
--

ALTER SEQUENCE app.merchant_wallet_transactions_id_seq OWNED BY app.merchant_wallet_transactions.id;


--
-- TOC entry 276 (class 1259 OID 16989)
-- Name: merchant_wallets; Type: TABLE; Schema: app; Owner: postgres
--

CREATE TABLE app.merchant_wallets (
    id bigint NOT NULL,
    merchant_id bigint NOT NULL,
    currency character(3) DEFAULT 'INR'::bpchar NOT NULL,
    total_sales numeric(19,4) DEFAULT 0 CONSTRAINT merchant_wallets_balance_not_null NOT NULL,
    status character varying(30) DEFAULT 'ACTIVE'::character varying NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    wallet_balance numeric(19,4) DEFAULT 0 NOT NULL,
    CONSTRAINT merchant_wallets_balance_check CHECK ((total_sales >= (0)::numeric)),
    CONSTRAINT merchant_wallets_wallet_balance_check CHECK ((wallet_balance >= (0)::numeric))
);


ALTER TABLE app.merchant_wallets OWNER TO postgres;

--
-- TOC entry 277 (class 1259 OID 17008)
-- Name: merchant_wallets_id_seq; Type: SEQUENCE; Schema: app; Owner: postgres
--

CREATE SEQUENCE app.merchant_wallets_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE app.merchant_wallets_id_seq OWNER TO postgres;

--
-- TOC entry 5462 (class 0 OID 0)
-- Dependencies: 277
-- Name: merchant_wallets_id_seq; Type: SEQUENCE OWNED BY; Schema: app; Owner: postgres
--

ALTER SEQUENCE app.merchant_wallets_id_seq OWNED BY app.merchant_wallets.id;


--
-- TOC entry 278 (class 1259 OID 17009)
-- Name: merchants; Type: TABLE; Schema: app; Owner: postgres
--

CREATE TABLE app.merchants (
    id bigint NOT NULL,
    category_id bigint NOT NULL,
    owner_user_id bigint NOT NULL,
    business_name character varying(200) NOT NULL,
    business_description text,
    mobile_number character varying(20) NOT NULL,
    email character varying(255),
    status character varying(30) DEFAULT 'PENDING'::character varying NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    merchant_code character varying(20) NOT NULL,
    qr_code_path character varying(500)
);


ALTER TABLE app.merchants OWNER TO postgres;

--
-- TOC entry 279 (class 1259 OID 17026)
-- Name: merchants_id_seq; Type: SEQUENCE; Schema: app; Owner: postgres
--

CREATE SEQUENCE app.merchants_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE app.merchants_id_seq OWNER TO postgres;

--
-- TOC entry 5463 (class 0 OID 0)
-- Dependencies: 279
-- Name: merchants_id_seq; Type: SEQUENCE OWNED BY; Schema: app; Owner: postgres
--

ALTER SEQUENCE app.merchants_id_seq OWNED BY app.merchants.id;


--
-- TOC entry 280 (class 1259 OID 17027)
-- Name: notification_notifications; Type: TABLE; Schema: app; Owner: postgres
--

CREATE TABLE app.notification_notifications (
    id bigint NOT NULL,
    user_id bigint NOT NULL,
    type character varying(50) NOT NULL,
    title character varying(255) NOT NULL,
    message text NOT NULL,
    reference_type character varying(50),
    reference_id bigint,
    is_read boolean DEFAULT false NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    read_at timestamp with time zone
);


ALTER TABLE app.notification_notifications OWNER TO postgres;

--
-- TOC entry 281 (class 1259 OID 17041)
-- Name: notification_notifications_id_seq; Type: SEQUENCE; Schema: app; Owner: postgres
--

CREATE SEQUENCE app.notification_notifications_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE app.notification_notifications_id_seq OWNER TO postgres;

--
-- TOC entry 5464 (class 0 OID 0)
-- Dependencies: 281
-- Name: notification_notifications_id_seq; Type: SEQUENCE OWNED BY; Schema: app; Owner: postgres
--

ALTER SEQUENCE app.notification_notifications_id_seq OWNED BY app.notification_notifications.id;


--
-- TOC entry 282 (class 1259 OID 17042)
-- Name: qr_merchant_qr_codes; Type: TABLE; Schema: app; Owner: postgres
--

CREATE TABLE app.qr_merchant_qr_codes (
    id bigint NOT NULL,
    merchant_id bigint NOT NULL,
    qr_code character varying(255) NOT NULL,
    qr_type character varying(30) DEFAULT 'MERCHANT'::character varying NOT NULL,
    status character varying(30) DEFAULT 'ACTIVE'::character varying NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL
);


ALTER TABLE app.qr_merchant_qr_codes OWNER TO postgres;

--
-- TOC entry 283 (class 1259 OID 17056)
-- Name: qr_merchant_qr_codes_id_seq; Type: SEQUENCE; Schema: app; Owner: postgres
--

CREATE SEQUENCE app.qr_merchant_qr_codes_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE app.qr_merchant_qr_codes_id_seq OWNER TO postgres;

--
-- TOC entry 5465 (class 0 OID 0)
-- Dependencies: 283
-- Name: qr_merchant_qr_codes_id_seq; Type: SEQUENCE OWNED BY; Schema: app; Owner: postgres
--

ALTER SEQUENCE app.qr_merchant_qr_codes_id_seq OWNED BY app.qr_merchant_qr_codes.id;


--
-- TOC entry 284 (class 1259 OID 17057)
-- Name: wallet_merchant_accounts_id_seq; Type: SEQUENCE; Schema: app; Owner: postgres
--

CREATE SEQUENCE app.wallet_merchant_accounts_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE app.wallet_merchant_accounts_id_seq OWNER TO postgres;

--
-- TOC entry 5466 (class 0 OID 0)
-- Dependencies: 284
-- Name: wallet_merchant_accounts_id_seq; Type: SEQUENCE OWNED BY; Schema: app; Owner: postgres
--

ALTER SEQUENCE app.wallet_merchant_accounts_id_seq OWNED BY app.customer_wallet_accounts.id;


--
-- TOC entry 285 (class 1259 OID 17058)
-- Name: wallet_transactions_id_seq; Type: SEQUENCE; Schema: app; Owner: postgres
--

CREATE SEQUENCE app.wallet_transactions_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE app.wallet_transactions_id_seq OWNER TO postgres;

--
-- TOC entry 5467 (class 0 OID 0)
-- Dependencies: 285
-- Name: wallet_transactions_id_seq; Type: SEQUENCE OWNED BY; Schema: app; Owner: postgres
--

ALTER SEQUENCE app.wallet_transactions_id_seq OWNED BY app.customer_wallet_transactions.id;


--
-- TOC entry 4919 (class 2604 OID 17059)
-- Name: audit_logs id; Type: DEFAULT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.audit_logs ALTER COLUMN id SET DEFAULT nextval('app.audit_logs_id_seq'::regclass);


--
-- TOC entry 4921 (class 2604 OID 17060)
-- Name: billing_bill_items id; Type: DEFAULT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.billing_bill_items ALTER COLUMN id SET DEFAULT nextval('app.billing_bill_items_id_seq'::regclass);


--
-- TOC entry 4924 (class 2604 OID 17061)
-- Name: billing_bill_payments id; Type: DEFAULT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.billing_bill_payments ALTER COLUMN id SET DEFAULT nextval('app.billing_bill_payments_id_seq'::regclass);


--
-- TOC entry 4926 (class 2604 OID 17062)
-- Name: billing_bills id; Type: DEFAULT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.billing_bills ALTER COLUMN id SET DEFAULT nextval('app.billing_bills_id_seq'::regclass);


--
-- TOC entry 4932 (class 2604 OID 17063)
-- Name: customer_families id; Type: DEFAULT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.customer_families ALTER COLUMN id SET DEFAULT nextval('app.customer_families_id_seq'::regclass);


--
-- TOC entry 4936 (class 2604 OID 17064)
-- Name: customer_family_invitations id; Type: DEFAULT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.customer_family_invitations ALTER COLUMN id SET DEFAULT nextval('app.customer_family_invitations_id_seq'::regclass);


--
-- TOC entry 4939 (class 2604 OID 17065)
-- Name: customer_family_members id; Type: DEFAULT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.customer_family_members ALTER COLUMN id SET DEFAULT nextval('app.customer_family_members_id_seq'::regclass);

ALTER TABLE ONLY app.customer_family_member_wallet_permissions
    ALTER COLUMN id SET DEFAULT nextval('app.customer_family_member_wallet_permissions_id_seq'::regclass);


--
-- TOC entry 4944 (class 2604 OID 17066)
-- Name: customer_family_merchants id; Type: DEFAULT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.customer_family_merchants ALTER COLUMN id SET DEFAULT nextval('app.customer_family_merchants_id_seq'::regclass);


--
-- TOC entry 4948 (class 2604 OID 17067)
-- Name: customer_merchant_customers id; Type: DEFAULT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.customer_merchant_customers ALTER COLUMN id SET DEFAULT nextval('app.customer_merchant_customers_id_seq'::regclass);


--
-- TOC entry 4952 (class 2604 OID 17068)
-- Name: customer_wallet_accounts id; Type: DEFAULT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.customer_wallet_accounts ALTER COLUMN id SET DEFAULT nextval('app.wallet_merchant_accounts_id_seq'::regclass);


--
-- TOC entry 4959 (class 2604 OID 17069)
-- Name: customer_wallet_transactions id; Type: DEFAULT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.customer_wallet_transactions ALTER COLUMN id SET DEFAULT nextval('app.wallet_transactions_id_seq'::regclass);


--
-- TOC entry 4961 (class 2604 OID 17070)
-- Name: customers id; Type: DEFAULT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.customers ALTER COLUMN id SET DEFAULT nextval('app.customers_id_seq'::regclass);


--
-- TOC entry 4965 (class 2604 OID 17071)
-- Name: identity_otp_verifications id; Type: DEFAULT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.identity_otp_verifications ALTER COLUMN id SET DEFAULT nextval('app.identity_otp_verifications_id_seq'::regclass);


--
-- TOC entry 4968 (class 2604 OID 17072)
-- Name: identity_permissions id; Type: DEFAULT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.identity_permissions ALTER COLUMN id SET DEFAULT nextval('app.identity_permissions_id_seq'::regclass);


--
-- TOC entry 4973 (class 2604 OID 17073)
-- Name: identity_roles id; Type: DEFAULT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.identity_roles ALTER COLUMN id SET DEFAULT nextval('app.identity_roles_id_seq'::regclass);


--
-- TOC entry 4978 (class 2604 OID 17074)
-- Name: identity_users id; Type: DEFAULT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.identity_users ALTER COLUMN id SET DEFAULT nextval('app.identity_users_id_seq'::regclass);


--
-- TOC entry 4982 (class 2604 OID 17075)
-- Name: loyalty_accounts id; Type: DEFAULT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.loyalty_accounts ALTER COLUMN id SET DEFAULT nextval('app.loyalty_accounts_id_seq'::regclass);


--
-- TOC entry 4988 (class 2604 OID 17076)
-- Name: loyalty_programs id; Type: DEFAULT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.loyalty_programs ALTER COLUMN id SET DEFAULT nextval('app.loyalty_programs_id_seq'::regclass);


--
-- TOC entry 4992 (class 2604 OID 17077)
-- Name: loyalty_redemptions id; Type: DEFAULT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.loyalty_redemptions ALTER COLUMN id SET DEFAULT nextval('app.loyalty_redemptions_id_seq'::regclass);


--
-- TOC entry 4995 (class 2604 OID 17078)
-- Name: loyalty_rewards id; Type: DEFAULT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.loyalty_rewards ALTER COLUMN id SET DEFAULT nextval('app.loyalty_rewards_id_seq'::regclass);


--
-- TOC entry 4999 (class 2604 OID 17079)
-- Name: loyalty_transactions id; Type: DEFAULT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.loyalty_transactions ALTER COLUMN id SET DEFAULT nextval('app.loyalty_transactions_id_seq'::regclass);


--
-- TOC entry 5003 (class 2604 OID 17080)
-- Name: merchant_addresses id; Type: DEFAULT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.merchant_addresses ALTER COLUMN id SET DEFAULT nextval('app.merchant_addresses_id_seq'::regclass);


--
-- TOC entry 5007 (class 2604 OID 17081)
-- Name: merchant_business_hours id; Type: DEFAULT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.merchant_business_hours ALTER COLUMN id SET DEFAULT nextval('app.merchant_business_hours_id_seq'::regclass);


--
-- TOC entry 5009 (class 2604 OID 17082)
-- Name: merchant_categories id; Type: DEFAULT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.merchant_categories ALTER COLUMN id SET DEFAULT nextval('app.merchant_categories_id_seq'::regclass);


--
-- TOC entry 5019 (class 2604 OID 17083)
-- Name: merchant_staff id; Type: DEFAULT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.merchant_staff ALTER COLUMN id SET DEFAULT nextval('app.merchant_staff_id_seq'::regclass);


--
-- TOC entry 5024 (class 2604 OID 17084)
-- Name: merchant_wallet_transactions id; Type: DEFAULT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.merchant_wallet_transactions ALTER COLUMN id SET DEFAULT nextval('app.merchant_wallet_transactions_id_seq'::regclass);


--
-- TOC entry 5026 (class 2604 OID 17085)
-- Name: merchant_wallets id; Type: DEFAULT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.merchant_wallets ALTER COLUMN id SET DEFAULT nextval('app.merchant_wallets_id_seq'::regclass);


--
-- TOC entry 5033 (class 2604 OID 17086)
-- Name: merchants id; Type: DEFAULT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.merchants ALTER COLUMN id SET DEFAULT nextval('app.merchants_id_seq'::regclass);


--
-- TOC entry 5037 (class 2604 OID 17087)
-- Name: notification_notifications id; Type: DEFAULT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.notification_notifications ALTER COLUMN id SET DEFAULT nextval('app.notification_notifications_id_seq'::regclass);


--
-- TOC entry 5040 (class 2604 OID 17088)
-- Name: qr_merchant_qr_codes id; Type: DEFAULT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.qr_merchant_qr_codes ALTER COLUMN id SET DEFAULT nextval('app.qr_merchant_qr_codes_id_seq'::regclass);


--
-- TOC entry 5070 (class 2606 OID 17090)
-- Name: audit_logs audit_logs_pkey; Type: CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.audit_logs
    ADD CONSTRAINT audit_logs_pkey PRIMARY KEY (id);


--
-- TOC entry 5076 (class 2606 OID 17092)
-- Name: billing_bill_items billing_bill_items_pkey; Type: CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.billing_bill_items
    ADD CONSTRAINT billing_bill_items_pkey PRIMARY KEY (id);


--
-- TOC entry 5079 (class 2606 OID 17094)
-- Name: billing_bill_payments billing_bill_payments_pkey; Type: CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.billing_bill_payments
    ADD CONSTRAINT billing_bill_payments_pkey PRIMARY KEY (id);


--
-- TOC entry 5085 (class 2606 OID 17096)
-- Name: billing_bills billing_bills_bill_number_key; Type: CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.billing_bills
    ADD CONSTRAINT billing_bills_bill_number_key UNIQUE (bill_number);


--
-- TOC entry 5087 (class 2606 OID 17098)
-- Name: billing_bills billing_bills_pkey; Type: CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.billing_bills
    ADD CONSTRAINT billing_bills_pkey PRIMARY KEY (id);


--
-- TOC entry 5093 (class 2606 OID 17100)
-- Name: customer_families customer_families_pkey; Type: CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.customer_families
    ADD CONSTRAINT customer_families_pkey PRIMARY KEY (id);


--
-- TOC entry 5097 (class 2606 OID 17102)
-- Name: customer_family_invitations customer_family_invitations_pkey; Type: CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.customer_family_invitations
    ADD CONSTRAINT customer_family_invitations_pkey PRIMARY KEY (id);


--
-- TOC entry 5101 (class 2606 OID 17104)
-- Name: customer_family_members customer_family_members_customer_family_id_user_id_key; Type: CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.customer_family_members
    ADD CONSTRAINT customer_family_members_customer_family_id_user_id_key UNIQUE (customer_family_id, user_id);


--
-- TOC entry 5103 (class 2606 OID 17106)
-- Name: customer_family_members customer_family_members_pkey; Type: CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.customer_family_members
    ADD CONSTRAINT customer_family_members_pkey PRIMARY KEY (id);

ALTER TABLE ONLY app.customer_family_member_wallet_permissions
    ADD CONSTRAINT customer_family_member_wallet_permissions_pkey PRIMARY KEY (id);

ALTER TABLE ONLY app.customer_family_member_wallet_permissions
    ADD CONSTRAINT uq_family_member_wallet_permission UNIQUE (family_member_id, wallet_account_id);


--
-- TOC entry 5107 (class 2606 OID 17108)
-- Name: customer_family_merchants customer_family_merchants_customer_family_id_merchant_id_key; Type: CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.customer_family_merchants
    ADD CONSTRAINT customer_family_merchants_customer_family_id_merchant_id_key UNIQUE (customer_family_id, merchant_id);


--
-- TOC entry 5109 (class 2606 OID 17110)
-- Name: customer_family_merchants customer_family_merchants_pkey; Type: CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.customer_family_merchants
    ADD CONSTRAINT customer_family_merchants_pkey PRIMARY KEY (id);


--
-- TOC entry 5113 (class 2606 OID 17112)
-- Name: customer_merchant_customers customer_merchant_customers_merchant_id_user_id_key; Type: CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.customer_merchant_customers
    ADD CONSTRAINT customer_merchant_customers_merchant_id_user_id_key UNIQUE (merchant_id, user_id);


--
-- TOC entry 5115 (class 2606 OID 17114)
-- Name: customer_merchant_customers customer_merchant_customers_pkey; Type: CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.customer_merchant_customers
    ADD CONSTRAINT customer_merchant_customers_pkey PRIMARY KEY (id);


--
-- TOC entry 5130 (class 2606 OID 17116)
-- Name: customers customers_pkey; Type: CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.customers
    ADD CONSTRAINT customers_pkey PRIMARY KEY (id);


--
-- TOC entry 5132 (class 2606 OID 17118)
-- Name: customers customers_user_id_key; Type: CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.customers
    ADD CONSTRAINT customers_user_id_key UNIQUE (user_id);


--
-- TOC entry 5136 (class 2606 OID 17120)
-- Name: identity_otp_verifications identity_otp_verifications_pkey; Type: CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.identity_otp_verifications
    ADD CONSTRAINT identity_otp_verifications_pkey PRIMARY KEY (id);


--
-- TOC entry 5140 (class 2606 OID 17122)
-- Name: identity_permissions identity_permissions_code_key; Type: CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.identity_permissions
    ADD CONSTRAINT identity_permissions_code_key UNIQUE (code);


--
-- TOC entry 5142 (class 2606 OID 17124)
-- Name: identity_permissions identity_permissions_pkey; Type: CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.identity_permissions
    ADD CONSTRAINT identity_permissions_pkey PRIMARY KEY (id);


--
-- TOC entry 5144 (class 2606 OID 17126)
-- Name: identity_role_permissions identity_role_permissions_pkey; Type: CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.identity_role_permissions
    ADD CONSTRAINT identity_role_permissions_pkey PRIMARY KEY (role_id, permission_id);


--
-- TOC entry 5147 (class 2606 OID 17128)
-- Name: identity_roles identity_roles_code_key; Type: CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.identity_roles
    ADD CONSTRAINT identity_roles_code_key UNIQUE (code);


--
-- TOC entry 5149 (class 2606 OID 17130)
-- Name: identity_roles identity_roles_pkey; Type: CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.identity_roles
    ADD CONSTRAINT identity_roles_pkey PRIMARY KEY (id);


--
-- TOC entry 5151 (class 2606 OID 17132)
-- Name: identity_user_roles identity_user_roles_pkey; Type: CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.identity_user_roles
    ADD CONSTRAINT identity_user_roles_pkey PRIMARY KEY (user_id, role_id);


--
-- TOC entry 5154 (class 2606 OID 17134)
-- Name: identity_users identity_users_email_key; Type: CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.identity_users
    ADD CONSTRAINT identity_users_email_key UNIQUE (email);


--
-- TOC entry 5156 (class 2606 OID 17136)
-- Name: identity_users identity_users_mobile_number_key; Type: CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.identity_users
    ADD CONSTRAINT identity_users_mobile_number_key UNIQUE (mobile_number);


--
-- TOC entry 5158 (class 2606 OID 17138)
-- Name: identity_users identity_users_pkey; Type: CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.identity_users
    ADD CONSTRAINT identity_users_pkey PRIMARY KEY (id);


--
-- TOC entry 5164 (class 2606 OID 17140)
-- Name: loyalty_accounts loyalty_accounts_loyalty_program_id_customer_family_id_key; Type: CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.loyalty_accounts
    ADD CONSTRAINT loyalty_accounts_loyalty_program_id_customer_family_id_key UNIQUE (loyalty_program_id, customer_family_id);


--
-- TOC entry 5166 (class 2606 OID 17142)
-- Name: loyalty_accounts loyalty_accounts_pkey; Type: CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.loyalty_accounts
    ADD CONSTRAINT loyalty_accounts_pkey PRIMARY KEY (id);


--
-- TOC entry 5169 (class 2606 OID 17144)
-- Name: loyalty_programs loyalty_programs_pkey; Type: CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.loyalty_programs
    ADD CONSTRAINT loyalty_programs_pkey PRIMARY KEY (id);


--
-- TOC entry 5174 (class 2606 OID 17146)
-- Name: loyalty_redemptions loyalty_redemptions_pkey; Type: CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.loyalty_redemptions
    ADD CONSTRAINT loyalty_redemptions_pkey PRIMARY KEY (id);


--
-- TOC entry 5177 (class 2606 OID 17148)
-- Name: loyalty_rewards loyalty_rewards_pkey; Type: CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.loyalty_rewards
    ADD CONSTRAINT loyalty_rewards_pkey PRIMARY KEY (id);


--
-- TOC entry 5181 (class 2606 OID 17150)
-- Name: loyalty_transactions loyalty_transactions_pkey; Type: CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.loyalty_transactions
    ADD CONSTRAINT loyalty_transactions_pkey PRIMARY KEY (id);


--
-- TOC entry 5184 (class 2606 OID 17152)
-- Name: merchant_addresses merchant_addresses_pkey; Type: CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.merchant_addresses
    ADD CONSTRAINT merchant_addresses_pkey PRIMARY KEY (id);


--
-- TOC entry 5187 (class 2606 OID 17154)
-- Name: merchant_business_hours merchant_business_hours_pkey; Type: CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.merchant_business_hours
    ADD CONSTRAINT merchant_business_hours_pkey PRIMARY KEY (id);


--
-- TOC entry 5189 (class 2606 OID 17156)
-- Name: merchant_categories merchant_categories_code_key; Type: CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.merchant_categories
    ADD CONSTRAINT merchant_categories_code_key UNIQUE (code);


--
-- TOC entry 5191 (class 2606 OID 17158)
-- Name: merchant_categories merchant_categories_pkey; Type: CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.merchant_categories
    ADD CONSTRAINT merchant_categories_pkey PRIMARY KEY (id);


--
-- TOC entry 5193 (class 2606 OID 17160)
-- Name: merchant_offers merchant_offers_pkey; Type: CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.merchant_offers
    ADD CONSTRAINT merchant_offers_pkey PRIMARY KEY (id);


--
-- TOC entry 5195 (class 2606 OID 17162)
-- Name: merchant_services merchant_services_pkey; Type: CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.merchant_services
    ADD CONSTRAINT merchant_services_pkey PRIMARY KEY (id);


--
-- TOC entry 5199 (class 2606 OID 17164)
-- Name: merchant_staff merchant_staff_merchant_id_user_id_key; Type: CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.merchant_staff
    ADD CONSTRAINT merchant_staff_merchant_id_user_id_key UNIQUE (merchant_id, user_id);


--
-- TOC entry 5201 (class 2606 OID 17166)
-- Name: merchant_staff merchant_staff_pkey; Type: CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.merchant_staff
    ADD CONSTRAINT merchant_staff_pkey PRIMARY KEY (id);


--
-- TOC entry 5206 (class 2606 OID 17168)
-- Name: merchant_wallet_transactions merchant_wallet_transactions_pkey; Type: CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.merchant_wallet_transactions
    ADD CONSTRAINT merchant_wallet_transactions_pkey PRIMARY KEY (id);


--
-- TOC entry 5208 (class 2606 OID 17170)
-- Name: merchant_wallet_transactions merchant_wallet_transactions_transaction_number_key; Type: CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.merchant_wallet_transactions
    ADD CONSTRAINT merchant_wallet_transactions_transaction_number_key UNIQUE (transaction_number);


--
-- TOC entry 5210 (class 2606 OID 17172)
-- Name: merchant_wallets merchant_wallets_merchant_id_key; Type: CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.merchant_wallets
    ADD CONSTRAINT merchant_wallets_merchant_id_key UNIQUE (merchant_id);


--
-- TOC entry 5212 (class 2606 OID 17174)
-- Name: merchant_wallets merchant_wallets_pkey; Type: CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.merchant_wallets
    ADD CONSTRAINT merchant_wallets_pkey PRIMARY KEY (id);


--
-- TOC entry 5218 (class 2606 OID 17176)
-- Name: merchants merchants_pkey; Type: CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.merchants
    ADD CONSTRAINT merchants_pkey PRIMARY KEY (id);


--
-- TOC entry 5224 (class 2606 OID 17178)
-- Name: notification_notifications notification_notifications_pkey; Type: CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.notification_notifications
    ADD CONSTRAINT notification_notifications_pkey PRIMARY KEY (id);


--
-- TOC entry 5227 (class 2606 OID 17180)
-- Name: qr_merchant_qr_codes qr_merchant_qr_codes_pkey; Type: CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.qr_merchant_qr_codes
    ADD CONSTRAINT qr_merchant_qr_codes_pkey PRIMARY KEY (id);


--
-- TOC entry 5229 (class 2606 OID 17182)
-- Name: qr_merchant_qr_codes qr_merchant_qr_codes_qr_code_key; Type: CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.qr_merchant_qr_codes
    ADD CONSTRAINT qr_merchant_qr_codes_qr_code_key UNIQUE (qr_code);


--
-- TOC entry 5134 (class 2606 OID 17184)
-- Name: customers uq_customers_customer_code; Type: CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.customers
    ADD CONSTRAINT uq_customers_customer_code UNIQUE (customer_code);


--
-- TOC entry 5220 (class 2606 OID 17186)
-- Name: merchants uq_merchants_merchant_code; Type: CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.merchants
    ADD CONSTRAINT uq_merchants_merchant_code UNIQUE (merchant_code);


--
-- TOC entry 5119 (class 2606 OID 17188)
-- Name: customer_wallet_accounts wallet_merchant_accounts_customer_family_id_merchant_id_key; Type: CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.customer_wallet_accounts
    ADD CONSTRAINT wallet_merchant_accounts_customer_family_id_merchant_id_key UNIQUE (customer_id, merchant_id);


--
-- TOC entry 5121 (class 2606 OID 17190)
-- Name: customer_wallet_accounts wallet_merchant_accounts_pkey; Type: CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.customer_wallet_accounts
    ADD CONSTRAINT wallet_merchant_accounts_pkey PRIMARY KEY (id);


--
-- TOC entry 5126 (class 2606 OID 17192)
-- Name: customer_wallet_transactions wallet_transactions_pkey; Type: CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.customer_wallet_transactions
    ADD CONSTRAINT wallet_transactions_pkey PRIMARY KEY (id);


--
-- TOC entry 5128 (class 2606 OID 17194)
-- Name: customer_wallet_transactions wallet_transactions_transaction_number_key; Type: CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.customer_wallet_transactions
    ADD CONSTRAINT wallet_transactions_transaction_number_key UNIQUE (transaction_number);


--
-- TOC entry 5071 (class 1259 OID 17195)
-- Name: idx_audit_logs_action; Type: INDEX; Schema: app; Owner: postgres
--

CREATE INDEX idx_audit_logs_action ON app.audit_logs USING btree (action);


--
-- TOC entry 5072 (class 1259 OID 17196)
-- Name: idx_audit_logs_entity; Type: INDEX; Schema: app; Owner: postgres
--

CREATE INDEX idx_audit_logs_entity ON app.audit_logs USING btree (entity_type, entity_id);


--
-- TOC entry 5073 (class 1259 OID 17197)
-- Name: idx_audit_logs_merchant_created; Type: INDEX; Schema: app; Owner: postgres
--

CREATE INDEX idx_audit_logs_merchant_created ON app.audit_logs USING btree (merchant_id, created_at DESC);


--
-- TOC entry 5074 (class 1259 OID 17198)
-- Name: idx_audit_logs_user_created; Type: INDEX; Schema: app; Owner: postgres
--

CREATE INDEX idx_audit_logs_user_created ON app.audit_logs USING btree (user_id, created_at DESC);


--
-- TOC entry 5077 (class 1259 OID 17199)
-- Name: idx_billing_bill_items_bill; Type: INDEX; Schema: app; Owner: postgres
--

CREATE INDEX idx_billing_bill_items_bill ON app.billing_bill_items USING btree (bill_id);


--
-- TOC entry 5080 (class 1259 OID 17200)
-- Name: idx_billing_bill_payments_bill; Type: INDEX; Schema: app; Owner: postgres
--

CREATE INDEX idx_billing_bill_payments_bill ON app.billing_bill_payments USING btree (bill_id);


--
-- TOC entry 5081 (class 1259 OID 17201)
-- Name: idx_billing_bill_payments_created_at; Type: INDEX; Schema: app; Owner: postgres
--

CREATE INDEX idx_billing_bill_payments_created_at ON app.billing_bill_payments USING btree (created_at DESC);


--
-- TOC entry 5082 (class 1259 OID 17202)
-- Name: idx_billing_bill_payments_method; Type: INDEX; Schema: app; Owner: postgres
--

CREATE INDEX idx_billing_bill_payments_method ON app.billing_bill_payments USING btree (payment_method);


--
-- TOC entry 5083 (class 1259 OID 17203)
-- Name: idx_billing_bill_payments_recorded_by; Type: INDEX; Schema: app; Owner: postgres
--

CREATE INDEX idx_billing_bill_payments_recorded_by ON app.billing_bill_payments USING btree (recorded_by_user_id);


--
-- TOC entry 5088 (class 1259 OID 17204)
-- Name: idx_billing_bills_account; Type: INDEX; Schema: app; Owner: postgres
--

CREATE INDEX idx_billing_bills_account ON app.billing_bills USING btree (merchant_account_id);


--
-- TOC entry 5089 (class 1259 OID 17205)
-- Name: idx_billing_bills_created_at; Type: INDEX; Schema: app; Owner: postgres
--

CREATE INDEX idx_billing_bills_created_at ON app.billing_bills USING btree (created_at DESC);


--
-- TOC entry 5090 (class 1259 OID 17206)
-- Name: idx_billing_bills_family_status; Type: INDEX; Schema: app; Owner: postgres
--

CREATE INDEX idx_billing_bills_family_status ON app.billing_bills USING btree (customer_family_id, status);


--
-- TOC entry 5091 (class 1259 OID 17207)
-- Name: idx_billing_bills_merchant_status; Type: INDEX; Schema: app; Owner: postgres
--

CREATE INDEX idx_billing_bills_merchant_status ON app.billing_bills USING btree (merchant_id, status);


--
-- TOC entry 5094 (class 1259 OID 17208)
-- Name: idx_customer_families_owner; Type: INDEX; Schema: app; Owner: postgres
--

CREATE INDEX idx_customer_families_owner ON app.customer_families USING btree (owner_user_id);

CREATE UNIQUE INDEX uq_customer_families_owner_user ON app.customer_families USING btree (owner_user_id);


--
-- TOC entry 5095 (class 1259 OID 17209)
-- Name: idx_customer_families_status; Type: INDEX; Schema: app; Owner: postgres
--

CREATE INDEX idx_customer_families_status ON app.customer_families USING btree (status);


--
-- TOC entry 5098 (class 1259 OID 17210)
-- Name: idx_customer_family_invitations_family_status; Type: INDEX; Schema: app; Owner: postgres
--

CREATE INDEX idx_customer_family_invitations_family_status ON app.customer_family_invitations USING btree (customer_family_id, status);


--
-- TOC entry 5099 (class 1259 OID 17211)
-- Name: idx_customer_family_invitations_mobile; Type: INDEX; Schema: app; Owner: postgres
--

CREATE INDEX idx_customer_family_invitations_mobile ON app.customer_family_invitations USING btree (mobile_number);

CREATE UNIQUE INDEX uq_family_invitations_pending_user
    ON app.customer_family_invitations USING btree (customer_family_id, invited_user_id)
    WHERE status = 'PENDING' AND invited_user_id IS NOT NULL;

CREATE UNIQUE INDEX uq_family_invitations_pending_mobile
    ON app.customer_family_invitations USING btree (customer_family_id, mobile_number)
    WHERE status = 'PENDING';


--
-- TOC entry 5104 (class 1259 OID 17212)
-- Name: idx_customer_family_members_family_status; Type: INDEX; Schema: app; Owner: postgres
--

CREATE INDEX idx_customer_family_members_family_status ON app.customer_family_members USING btree (customer_family_id, status);


--
-- TOC entry 5105 (class 1259 OID 17213)
-- Name: idx_customer_family_members_user; Type: INDEX; Schema: app; Owner: postgres
--

CREATE INDEX idx_customer_family_members_user ON app.customer_family_members USING btree (user_id);

CREATE INDEX idx_family_member_wallet_permissions_member
    ON app.customer_family_member_wallet_permissions USING btree (family_member_id);


--
-- TOC entry 5110 (class 1259 OID 17214)
-- Name: idx_customer_family_merchants_family_status; Type: INDEX; Schema: app; Owner: postgres
--

CREATE INDEX idx_customer_family_merchants_family_status ON app.customer_family_merchants USING btree (customer_family_id, status);


--
-- TOC entry 5111 (class 1259 OID 17215)
-- Name: idx_customer_family_merchants_merchant; Type: INDEX; Schema: app; Owner: postgres
--

CREATE INDEX idx_customer_family_merchants_merchant ON app.customer_family_merchants USING btree (merchant_id);


--
-- TOC entry 5116 (class 1259 OID 17216)
-- Name: idx_customer_merchant_customers_merchant_status; Type: INDEX; Schema: app; Owner: postgres
--

CREATE INDEX idx_customer_merchant_customers_merchant_status ON app.customer_merchant_customers USING btree (merchant_id, status);


--
-- TOC entry 5117 (class 1259 OID 17217)
-- Name: idx_customer_merchant_customers_user; Type: INDEX; Schema: app; Owner: postgres
--

CREATE INDEX idx_customer_merchant_customers_user ON app.customer_merchant_customers USING btree (user_id);


--
-- TOC entry 5137 (class 1259 OID 17218)
-- Name: idx_identity_otp_expires; Type: INDEX; Schema: app; Owner: postgres
--

CREATE INDEX idx_identity_otp_expires ON app.identity_otp_verifications USING btree (expires_at);


--
-- TOC entry 5138 (class 1259 OID 17219)
-- Name: idx_identity_otp_mobile_purpose; Type: INDEX; Schema: app; Owner: postgres
--

CREATE INDEX idx_identity_otp_mobile_purpose ON app.identity_otp_verifications USING btree (mobile_number, purpose);


--
-- TOC entry 5145 (class 1259 OID 17220)
-- Name: idx_identity_role_permissions_permission; Type: INDEX; Schema: app; Owner: postgres
--

CREATE INDEX idx_identity_role_permissions_permission ON app.identity_role_permissions USING btree (permission_id);


--
-- TOC entry 5152 (class 1259 OID 17221)
-- Name: idx_identity_user_roles_role; Type: INDEX; Schema: app; Owner: postgres
--

CREATE INDEX idx_identity_user_roles_role ON app.identity_user_roles USING btree (role_id);


--
-- TOC entry 5159 (class 1259 OID 17222)
-- Name: idx_identity_users_status; Type: INDEX; Schema: app; Owner: postgres
--

CREATE INDEX idx_identity_users_status ON app.identity_users USING btree (status);


--
-- TOC entry 5160 (class 1259 OID 17223)
-- Name: idx_loyalty_accounts_family; Type: INDEX; Schema: app; Owner: postgres
--

CREATE INDEX idx_loyalty_accounts_family ON app.loyalty_accounts USING btree (customer_family_id);


--
-- TOC entry 5161 (class 1259 OID 17224)
-- Name: idx_loyalty_accounts_merchant; Type: INDEX; Schema: app; Owner: postgres
--

CREATE INDEX idx_loyalty_accounts_merchant ON app.loyalty_accounts USING btree (merchant_id);


--
-- TOC entry 5162 (class 1259 OID 17225)
-- Name: idx_loyalty_accounts_program_status; Type: INDEX; Schema: app; Owner: postgres
--

CREATE INDEX idx_loyalty_accounts_program_status ON app.loyalty_accounts USING btree (loyalty_program_id, status);


--
-- TOC entry 5167 (class 1259 OID 17226)
-- Name: idx_loyalty_programs_merchant_status; Type: INDEX; Schema: app; Owner: postgres
--

CREATE INDEX idx_loyalty_programs_merchant_status ON app.loyalty_programs USING btree (merchant_id, status);


--
-- TOC entry 5170 (class 1259 OID 17227)
-- Name: idx_loyalty_redemptions_account; Type: INDEX; Schema: app; Owner: postgres
--

CREATE INDEX idx_loyalty_redemptions_account ON app.loyalty_redemptions USING btree (loyalty_account_id);


--
-- TOC entry 5171 (class 1259 OID 17228)
-- Name: idx_loyalty_redemptions_bill; Type: INDEX; Schema: app; Owner: postgres
--

CREATE INDEX idx_loyalty_redemptions_bill ON app.loyalty_redemptions USING btree (bill_id);


--
-- TOC entry 5172 (class 1259 OID 17229)
-- Name: idx_loyalty_redemptions_reward; Type: INDEX; Schema: app; Owner: postgres
--

CREATE INDEX idx_loyalty_redemptions_reward ON app.loyalty_redemptions USING btree (reward_id);


--
-- TOC entry 5175 (class 1259 OID 17230)
-- Name: idx_loyalty_rewards_program_status; Type: INDEX; Schema: app; Owner: postgres
--

CREATE INDEX idx_loyalty_rewards_program_status ON app.loyalty_rewards USING btree (loyalty_program_id, status);


--
-- TOC entry 5178 (class 1259 OID 17231)
-- Name: idx_loyalty_transactions_account_created; Type: INDEX; Schema: app; Owner: postgres
--

CREATE INDEX idx_loyalty_transactions_account_created ON app.loyalty_transactions USING btree (loyalty_account_id, created_at DESC);


--
-- TOC entry 5179 (class 1259 OID 17232)
-- Name: idx_loyalty_transactions_reference; Type: INDEX; Schema: app; Owner: postgres
--

CREATE INDEX idx_loyalty_transactions_reference ON app.loyalty_transactions USING btree (reference_type, reference_id);


--
-- TOC entry 5182 (class 1259 OID 17233)
-- Name: idx_merchant_addresses_merchant; Type: INDEX; Schema: app; Owner: postgres
--

CREATE INDEX idx_merchant_addresses_merchant ON app.merchant_addresses USING btree (merchant_id);


--
-- TOC entry 5185 (class 1259 OID 17234)
-- Name: idx_merchant_business_hours_merchant; Type: INDEX; Schema: app; Owner: postgres
--

CREATE INDEX idx_merchant_business_hours_merchant ON app.merchant_business_hours USING btree (merchant_id);


--
-- TOC entry 5196 (class 1259 OID 17235)
-- Name: idx_merchant_staff_merchant_status; Type: INDEX; Schema: app; Owner: postgres
--

CREATE INDEX idx_merchant_staff_merchant_status ON app.merchant_staff USING btree (merchant_id, status);


--
-- TOC entry 5197 (class 1259 OID 17236)
-- Name: idx_merchant_staff_user; Type: INDEX; Schema: app; Owner: postgres
--

CREATE INDEX idx_merchant_staff_user ON app.merchant_staff USING btree (user_id);


--
-- TOC entry 5202 (class 1259 OID 17237)
-- Name: idx_merchant_wallet_transactions_method; Type: INDEX; Schema: app; Owner: postgres
--

CREATE INDEX idx_merchant_wallet_transactions_method ON app.merchant_wallet_transactions USING btree (payment_method);


--
-- TOC entry 5203 (class 1259 OID 17238)
-- Name: idx_merchant_wallet_transactions_reference; Type: INDEX; Schema: app; Owner: postgres
--

CREATE INDEX idx_merchant_wallet_transactions_reference ON app.merchant_wallet_transactions USING btree (reference_type, reference_id);


--
-- TOC entry 5204 (class 1259 OID 17239)
-- Name: idx_merchant_wallet_transactions_wallet_created; Type: INDEX; Schema: app; Owner: postgres
--

CREATE INDEX idx_merchant_wallet_transactions_wallet_created ON app.merchant_wallet_transactions USING btree (merchant_wallet_id, created_at DESC);

CREATE INDEX idx_merchant_wallet_transactions_dashboard_sales
    ON app.merchant_wallet_transactions USING btree (merchant_wallet_id, created_at)
    INCLUDE (amount)
    WHERE ((reference_type)::text = 'CUSTOMER_MERCHANT_TRANSFER'::text)
      AND ((transaction_type)::text = 'CREDIT'::text)
      AND ((status)::text = 'SUCCESS'::text);


--
-- TOC entry 5213 (class 1259 OID 17240)
-- Name: idx_merchants_category; Type: INDEX; Schema: app; Owner: postgres
--

CREATE INDEX idx_merchants_category ON app.merchants USING btree (category_id);


--
-- TOC entry 5214 (class 1259 OID 17241)
-- Name: idx_merchants_mobile; Type: INDEX; Schema: app; Owner: postgres
--

CREATE INDEX idx_merchants_mobile ON app.merchants USING btree (mobile_number);


--
-- TOC entry 5215 (class 1259 OID 17242)
-- Name: idx_merchants_owner; Type: INDEX; Schema: app; Owner: postgres
--

CREATE INDEX idx_merchants_owner ON app.merchants USING btree (owner_user_id);


--
-- TOC entry 5216 (class 1259 OID 17243)
-- Name: idx_merchants_status; Type: INDEX; Schema: app; Owner: postgres
--

CREATE INDEX idx_merchants_status ON app.merchants USING btree (status);


--
-- TOC entry 5221 (class 1259 OID 17244)
-- Name: idx_notification_notifications_reference; Type: INDEX; Schema: app; Owner: postgres
--

CREATE INDEX idx_notification_notifications_reference ON app.notification_notifications USING btree (reference_type, reference_id);


--
-- TOC entry 5222 (class 1259 OID 17245)
-- Name: idx_notification_notifications_user_unread; Type: INDEX; Schema: app; Owner: postgres
--

CREATE INDEX idx_notification_notifications_user_unread ON app.notification_notifications USING btree (user_id, is_read, created_at DESC);


--
-- TOC entry 5225 (class 1259 OID 17246)
-- Name: idx_qr_merchant_qr_codes_merchant_status; Type: INDEX; Schema: app; Owner: postgres
--

CREATE INDEX idx_qr_merchant_qr_codes_merchant_status ON app.qr_merchant_qr_codes USING btree (merchant_id, status);


--
-- TOC entry 5122 (class 1259 OID 17247)
-- Name: idx_wallet_transactions_account_created; Type: INDEX; Schema: app; Owner: postgres
--

CREATE INDEX idx_wallet_transactions_account_created ON app.customer_wallet_transactions USING btree (merchant_account_id, created_at DESC);


--
-- TOC entry 5123 (class 1259 OID 17248)
-- Name: idx_wallet_transactions_reference; Type: INDEX; Schema: app; Owner: postgres
--

CREATE INDEX idx_wallet_transactions_reference ON app.customer_wallet_transactions USING btree (reference_type, reference_id);


--
-- TOC entry 5125 (class 1259 OID 17250)
-- Name: uq_customer_wallet_transactions_actor_idempotency; Type: INDEX; Schema: app; Owner: postgres
--

CREATE UNIQUE INDEX uq_customer_wallet_transactions_actor_idempotency
    ON app.customer_wallet_transactions USING btree (performed_by_user_id, idempotency_key)
    WHERE (idempotency_key IS NOT NULL);

CREATE UNIQUE INDEX uq_merchant_wallet_transactions_actor_idempotency
    ON app.merchant_wallet_transactions USING btree (performed_by_user_id, idempotency_key)
    WHERE (idempotency_key IS NOT NULL);


--
-- TOC entry 5124 (class 1259 OID 17249)
-- Name: idx_wallet_transactions_type; Type: INDEX; Schema: app; Owner: postgres
--

CREATE INDEX idx_wallet_transactions_type ON app.customer_wallet_transactions USING btree (transaction_type);


--
-- TOC entry 5230 (class 2606 OID 17250)
-- Name: audit_logs audit_logs_merchant_id_fkey; Type: FK CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.audit_logs
    ADD CONSTRAINT audit_logs_merchant_id_fkey FOREIGN KEY (merchant_id) REFERENCES app.merchants(id);


--
-- TOC entry 5231 (class 2606 OID 17255)
-- Name: audit_logs audit_logs_user_id_fkey; Type: FK CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.audit_logs
    ADD CONSTRAINT audit_logs_user_id_fkey FOREIGN KEY (user_id) REFERENCES app.identity_users(id);


--
-- TOC entry 5232 (class 2606 OID 17260)
-- Name: billing_bill_items billing_bill_items_bill_id_fkey; Type: FK CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.billing_bill_items
    ADD CONSTRAINT billing_bill_items_bill_id_fkey FOREIGN KEY (bill_id) REFERENCES app.billing_bills(id) ON DELETE CASCADE;


--
-- TOC entry 5233 (class 2606 OID 17265)
-- Name: billing_bill_payments billing_bill_payments_bill_id_fkey; Type: FK CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.billing_bill_payments
    ADD CONSTRAINT billing_bill_payments_bill_id_fkey FOREIGN KEY (bill_id) REFERENCES app.billing_bills(id);


--
-- TOC entry 5234 (class 2606 OID 17270)
-- Name: billing_bill_payments billing_bill_payments_merchant_account_id_fkey; Type: FK CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.billing_bill_payments
    ADD CONSTRAINT billing_bill_payments_merchant_account_id_fkey FOREIGN KEY (merchant_account_id) REFERENCES app.customer_wallet_accounts(id);


--
-- TOC entry 5235 (class 2606 OID 17275)
-- Name: billing_bill_payments billing_bill_payments_merchant_wallet_transaction_id_fkey; Type: FK CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.billing_bill_payments
    ADD CONSTRAINT billing_bill_payments_merchant_wallet_transaction_id_fkey FOREIGN KEY (merchant_wallet_transaction_id) REFERENCES app.merchant_wallet_transactions(id);


--
-- TOC entry 5236 (class 2606 OID 17280)
-- Name: billing_bill_payments billing_bill_payments_recorded_by_user_id_fkey; Type: FK CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.billing_bill_payments
    ADD CONSTRAINT billing_bill_payments_recorded_by_user_id_fkey FOREIGN KEY (recorded_by_user_id) REFERENCES app.identity_users(id);


--
-- TOC entry 5237 (class 2606 OID 17285)
-- Name: billing_bill_payments billing_bill_payments_wallet_transaction_id_fkey; Type: FK CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.billing_bill_payments
    ADD CONSTRAINT billing_bill_payments_wallet_transaction_id_fkey FOREIGN KEY (wallet_transaction_id) REFERENCES app.customer_wallet_transactions(id);


--
-- TOC entry 5238 (class 2606 OID 17290)
-- Name: billing_bills billing_bills_created_by_user_id_fkey; Type: FK CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.billing_bills
    ADD CONSTRAINT billing_bills_created_by_user_id_fkey FOREIGN KEY (created_by_user_id) REFERENCES app.identity_users(id);


--
-- TOC entry 5239 (class 2606 OID 17295)
-- Name: billing_bills billing_bills_customer_family_id_fkey; Type: FK CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.billing_bills
    ADD CONSTRAINT billing_bills_customer_family_id_fkey FOREIGN KEY (customer_family_id) REFERENCES app.customer_families(id);


--
-- TOC entry 5240 (class 2606 OID 17300)
-- Name: billing_bills billing_bills_merchant_account_id_fkey; Type: FK CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.billing_bills
    ADD CONSTRAINT billing_bills_merchant_account_id_fkey FOREIGN KEY (merchant_account_id) REFERENCES app.customer_wallet_accounts(id);


--
-- TOC entry 5241 (class 2606 OID 17305)
-- Name: billing_bills billing_bills_merchant_id_fkey; Type: FK CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.billing_bills
    ADD CONSTRAINT billing_bills_merchant_id_fkey FOREIGN KEY (merchant_id) REFERENCES app.merchants(id);


--
-- TOC entry 5242 (class 2606 OID 17310)
-- Name: customer_families customer_families_owner_user_id_fkey; Type: FK CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.customer_families
    ADD CONSTRAINT customer_families_owner_user_id_fkey FOREIGN KEY (owner_user_id) REFERENCES app.identity_users(id);

ALTER TABLE ONLY app.customer_families
    ADD CONSTRAINT customer_families_owner_customer_fkey FOREIGN KEY (owner_user_id) REFERENCES app.customers(user_id);


--
-- TOC entry 5243 (class 2606 OID 17315)
-- Name: customer_family_invitations customer_family_invitations_customer_family_id_fkey; Type: FK CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.customer_family_invitations
    ADD CONSTRAINT customer_family_invitations_customer_family_id_fkey FOREIGN KEY (customer_family_id) REFERENCES app.customer_families(id);


--
-- TOC entry 5244 (class 2606 OID 17320)
-- Name: customer_family_invitations customer_family_invitations_invited_by_user_id_fkey; Type: FK CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.customer_family_invitations
    ADD CONSTRAINT customer_family_invitations_invited_by_user_id_fkey FOREIGN KEY (invited_by_user_id) REFERENCES app.identity_users(id);


--
-- TOC entry 5245 (class 2606 OID 17325)
-- Name: customer_family_invitations customer_family_invitations_invited_user_id_fkey; Type: FK CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.customer_family_invitations
    ADD CONSTRAINT customer_family_invitations_invited_user_id_fkey FOREIGN KEY (invited_user_id) REFERENCES app.identity_users(id);

ALTER TABLE ONLY app.customer_family_invitation_wallet_permissions
    ADD CONSTRAINT family_invitation_wallet_permissions_invitation_fkey
    FOREIGN KEY (invitation_id) REFERENCES app.customer_family_invitations(id) ON DELETE CASCADE;

ALTER TABLE ONLY app.customer_family_invitation_wallet_permissions
    ADD CONSTRAINT family_invitation_wallet_permissions_account_fkey
    FOREIGN KEY (wallet_account_id) REFERENCES app.customer_wallet_accounts(id) ON DELETE CASCADE;


--
-- TOC entry 5246 (class 2606 OID 17330)
-- Name: customer_family_members customer_family_members_customer_family_id_fkey; Type: FK CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.customer_family_members
    ADD CONSTRAINT customer_family_members_customer_family_id_fkey FOREIGN KEY (customer_family_id) REFERENCES app.customer_families(id);


--
-- TOC entry 5247 (class 2606 OID 17335)
-- Name: customer_family_members customer_family_members_user_id_fkey; Type: FK CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.customer_family_members
    ADD CONSTRAINT customer_family_members_user_id_fkey FOREIGN KEY (user_id) REFERENCES app.identity_users(id);

ALTER TABLE ONLY app.customer_family_member_wallet_permissions
    ADD CONSTRAINT family_member_wallet_permissions_member_fkey
    FOREIGN KEY (family_member_id) REFERENCES app.customer_family_members(id) ON DELETE CASCADE;

ALTER TABLE ONLY app.customer_family_member_wallet_permissions
    ADD CONSTRAINT family_member_wallet_permissions_account_fkey
    FOREIGN KEY (wallet_account_id) REFERENCES app.customer_wallet_accounts(id) ON DELETE CASCADE;


--
-- TOC entry 5248 (class 2606 OID 17340)
-- Name: customer_family_merchants customer_family_merchants_customer_family_id_fkey; Type: FK CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.customer_family_merchants
    ADD CONSTRAINT customer_family_merchants_customer_family_id_fkey FOREIGN KEY (customer_family_id) REFERENCES app.customer_families(id);


--
-- TOC entry 5249 (class 2606 OID 17345)
-- Name: customer_family_merchants customer_family_merchants_merchant_id_fkey; Type: FK CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.customer_family_merchants
    ADD CONSTRAINT customer_family_merchants_merchant_id_fkey FOREIGN KEY (merchant_id) REFERENCES app.merchants(id);


--
-- TOC entry 5250 (class 2606 OID 17350)
-- Name: customer_merchant_customers customer_merchant_customers_merchant_id_fkey; Type: FK CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.customer_merchant_customers
    ADD CONSTRAINT customer_merchant_customers_merchant_id_fkey FOREIGN KEY (merchant_id) REFERENCES app.merchants(id);


--
-- TOC entry 5251 (class 2606 OID 17355)
-- Name: customer_merchant_customers customer_merchant_customers_user_id_fkey; Type: FK CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.customer_merchant_customers
    ADD CONSTRAINT customer_merchant_customers_user_id_fkey FOREIGN KEY (user_id) REFERENCES app.identity_users(id);


--
-- TOC entry 5252 (class 2606 OID 17360)
-- Name: customer_wallet_accounts customer_wallet_accounts_customer_id_fkey; Type: FK CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.customer_wallet_accounts
    ADD CONSTRAINT customer_wallet_accounts_customer_id_fkey FOREIGN KEY (customer_id) REFERENCES app.identity_users(id);


--
-- TOC entry 5256 (class 2606 OID 17365)
-- Name: customers customers_user_id_fkey; Type: FK CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.customers
    ADD CONSTRAINT customers_user_id_fkey FOREIGN KEY (user_id) REFERENCES app.identity_users(id);


--
-- TOC entry 5257 (class 2606 OID 17370)
-- Name: identity_role_permissions identity_role_permissions_permission_id_fkey; Type: FK CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.identity_role_permissions
    ADD CONSTRAINT identity_role_permissions_permission_id_fkey FOREIGN KEY (permission_id) REFERENCES app.identity_permissions(id);


--
-- TOC entry 5258 (class 2606 OID 17375)
-- Name: identity_role_permissions identity_role_permissions_role_id_fkey; Type: FK CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.identity_role_permissions
    ADD CONSTRAINT identity_role_permissions_role_id_fkey FOREIGN KEY (role_id) REFERENCES app.identity_roles(id);


--
-- TOC entry 5259 (class 2606 OID 17380)
-- Name: identity_user_roles identity_user_roles_role_id_fkey; Type: FK CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.identity_user_roles
    ADD CONSTRAINT identity_user_roles_role_id_fkey FOREIGN KEY (role_id) REFERENCES app.identity_roles(id);


--
-- TOC entry 5260 (class 2606 OID 17385)
-- Name: identity_user_roles identity_user_roles_user_id_fkey; Type: FK CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.identity_user_roles
    ADD CONSTRAINT identity_user_roles_user_id_fkey FOREIGN KEY (user_id) REFERENCES app.identity_users(id);


--
-- TOC entry 5261 (class 2606 OID 17390)
-- Name: loyalty_accounts loyalty_accounts_customer_family_id_fkey; Type: FK CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.loyalty_accounts
    ADD CONSTRAINT loyalty_accounts_customer_family_id_fkey FOREIGN KEY (customer_family_id) REFERENCES app.customer_families(id);


--
-- TOC entry 5262 (class 2606 OID 17395)
-- Name: loyalty_accounts loyalty_accounts_loyalty_program_id_fkey; Type: FK CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.loyalty_accounts
    ADD CONSTRAINT loyalty_accounts_loyalty_program_id_fkey FOREIGN KEY (loyalty_program_id) REFERENCES app.loyalty_programs(id);


--
-- TOC entry 5263 (class 2606 OID 17400)
-- Name: loyalty_accounts loyalty_accounts_merchant_id_fkey; Type: FK CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.loyalty_accounts
    ADD CONSTRAINT loyalty_accounts_merchant_id_fkey FOREIGN KEY (merchant_id) REFERENCES app.merchants(id);


--
-- TOC entry 5264 (class 2606 OID 17405)
-- Name: loyalty_programs loyalty_programs_created_by_user_id_fkey; Type: FK CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.loyalty_programs
    ADD CONSTRAINT loyalty_programs_created_by_user_id_fkey FOREIGN KEY (created_by_user_id) REFERENCES app.identity_users(id);


--
-- TOC entry 5265 (class 2606 OID 17410)
-- Name: loyalty_programs loyalty_programs_merchant_id_fkey; Type: FK CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.loyalty_programs
    ADD CONSTRAINT loyalty_programs_merchant_id_fkey FOREIGN KEY (merchant_id) REFERENCES app.merchants(id);


--
-- TOC entry 5266 (class 2606 OID 17415)
-- Name: loyalty_redemptions loyalty_redemptions_bill_id_fkey; Type: FK CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.loyalty_redemptions
    ADD CONSTRAINT loyalty_redemptions_bill_id_fkey FOREIGN KEY (bill_id) REFERENCES app.billing_bills(id);


--
-- TOC entry 5267 (class 2606 OID 17420)
-- Name: loyalty_redemptions loyalty_redemptions_loyalty_account_id_fkey; Type: FK CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.loyalty_redemptions
    ADD CONSTRAINT loyalty_redemptions_loyalty_account_id_fkey FOREIGN KEY (loyalty_account_id) REFERENCES app.loyalty_accounts(id);


--
-- TOC entry 5268 (class 2606 OID 17425)
-- Name: loyalty_redemptions loyalty_redemptions_redeemed_by_user_id_fkey; Type: FK CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.loyalty_redemptions
    ADD CONSTRAINT loyalty_redemptions_redeemed_by_user_id_fkey FOREIGN KEY (redeemed_by_user_id) REFERENCES app.identity_users(id);


--
-- TOC entry 5269 (class 2606 OID 17430)
-- Name: loyalty_redemptions loyalty_redemptions_reward_id_fkey; Type: FK CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.loyalty_redemptions
    ADD CONSTRAINT loyalty_redemptions_reward_id_fkey FOREIGN KEY (reward_id) REFERENCES app.loyalty_rewards(id);


--
-- TOC entry 5270 (class 2606 OID 17435)
-- Name: loyalty_rewards loyalty_rewards_loyalty_program_id_fkey; Type: FK CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.loyalty_rewards
    ADD CONSTRAINT loyalty_rewards_loyalty_program_id_fkey FOREIGN KEY (loyalty_program_id) REFERENCES app.loyalty_programs(id);


--
-- TOC entry 5271 (class 2606 OID 17440)
-- Name: loyalty_transactions loyalty_transactions_created_by_user_id_fkey; Type: FK CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.loyalty_transactions
    ADD CONSTRAINT loyalty_transactions_created_by_user_id_fkey FOREIGN KEY (created_by_user_id) REFERENCES app.identity_users(id);


--
-- TOC entry 5272 (class 2606 OID 17445)
-- Name: loyalty_transactions loyalty_transactions_loyalty_account_id_fkey; Type: FK CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.loyalty_transactions
    ADD CONSTRAINT loyalty_transactions_loyalty_account_id_fkey FOREIGN KEY (loyalty_account_id) REFERENCES app.loyalty_accounts(id);


--
-- TOC entry 5273 (class 2606 OID 17450)
-- Name: merchant_addresses merchant_addresses_merchant_id_fkey; Type: FK CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.merchant_addresses
    ADD CONSTRAINT merchant_addresses_merchant_id_fkey FOREIGN KEY (merchant_id) REFERENCES app.merchants(id);


--
-- TOC entry 5274 (class 2606 OID 17455)
-- Name: merchant_business_hours merchant_business_hours_merchant_id_fkey; Type: FK CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.merchant_business_hours
    ADD CONSTRAINT merchant_business_hours_merchant_id_fkey FOREIGN KEY (merchant_id) REFERENCES app.merchants(id);


--
-- TOC entry 5275 (class 2606 OID 17460)
-- Name: merchant_offers merchant_offers_merchant_id_fkey; Type: FK CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.merchant_offers
    ADD CONSTRAINT merchant_offers_merchant_id_fkey FOREIGN KEY (merchant_id) REFERENCES app.merchants(id);


--
-- TOC entry 5276 (class 2606 OID 17465)
-- Name: merchant_services merchant_services_merchant_id_fkey; Type: FK CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.merchant_services
    ADD CONSTRAINT merchant_services_merchant_id_fkey FOREIGN KEY (merchant_id) REFERENCES app.merchants(id);


--
-- TOC entry 5277 (class 2606 OID 17470)
-- Name: merchant_staff merchant_staff_merchant_id_fkey; Type: FK CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.merchant_staff
    ADD CONSTRAINT merchant_staff_merchant_id_fkey FOREIGN KEY (merchant_id) REFERENCES app.merchants(id);


--
-- TOC entry 5278 (class 2606 OID 17475)
-- Name: merchant_staff merchant_staff_user_id_fkey; Type: FK CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.merchant_staff
    ADD CONSTRAINT merchant_staff_user_id_fkey FOREIGN KEY (user_id) REFERENCES app.identity_users(id);


--
-- TOC entry 5279 (class 2606 OID 17480)
-- Name: merchant_wallet_transactions merchant_wallet_transactions_merchant_wallet_id_fkey; Type: FK CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.merchant_wallet_transactions
    ADD CONSTRAINT merchant_wallet_transactions_merchant_wallet_id_fkey FOREIGN KEY (merchant_wallet_id) REFERENCES app.merchant_wallets(id);


--
-- TOC entry 5280 (class 2606 OID 17485)
-- Name: merchant_wallet_transactions merchant_wallet_transactions_performed_by_user_id_fkey; Type: FK CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.merchant_wallet_transactions
    ADD CONSTRAINT merchant_wallet_transactions_performed_by_user_id_fkey FOREIGN KEY (performed_by_user_id) REFERENCES app.identity_users(id);


--
-- TOC entry 5281 (class 2606 OID 17490)
-- Name: merchant_wallets merchant_wallets_merchant_id_fkey; Type: FK CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.merchant_wallets
    ADD CONSTRAINT merchant_wallets_merchant_id_fkey FOREIGN KEY (merchant_id) REFERENCES app.merchants(id);


--
-- TOC entry 5282 (class 2606 OID 17495)
-- Name: merchants merchants_category_id_fkey; Type: FK CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.merchants
    ADD CONSTRAINT merchants_category_id_fkey FOREIGN KEY (category_id) REFERENCES app.merchant_categories(id);


--
-- TOC entry 5283 (class 2606 OID 17500)
-- Name: merchants merchants_owner_user_id_fkey; Type: FK CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.merchants
    ADD CONSTRAINT merchants_owner_user_id_fkey FOREIGN KEY (owner_user_id) REFERENCES app.identity_users(id);


--
-- TOC entry 5284 (class 2606 OID 17505)
-- Name: notification_notifications notification_notifications_user_id_fkey; Type: FK CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.notification_notifications
    ADD CONSTRAINT notification_notifications_user_id_fkey FOREIGN KEY (user_id) REFERENCES app.identity_users(id);


--
-- TOC entry 5285 (class 2606 OID 17510)
-- Name: qr_merchant_qr_codes qr_merchant_qr_codes_merchant_id_fkey; Type: FK CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.qr_merchant_qr_codes
    ADD CONSTRAINT qr_merchant_qr_codes_merchant_id_fkey FOREIGN KEY (merchant_id) REFERENCES app.merchants(id);


--
-- TOC entry 5253 (class 2606 OID 17515)
-- Name: customer_wallet_accounts wallet_merchant_accounts_merchant_id_fkey; Type: FK CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.customer_wallet_accounts
    ADD CONSTRAINT wallet_merchant_accounts_merchant_id_fkey FOREIGN KEY (merchant_id) REFERENCES app.merchants(id);


--
-- TOC entry 5254 (class 2606 OID 17520)
-- Name: customer_wallet_transactions wallet_transactions_merchant_account_id_fkey; Type: FK CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.customer_wallet_transactions
    ADD CONSTRAINT wallet_transactions_merchant_account_id_fkey FOREIGN KEY (merchant_account_id) REFERENCES app.customer_wallet_accounts(id);


--
-- TOC entry 5255 (class 2606 OID 17525)
-- Name: customer_wallet_transactions wallet_transactions_performed_by_user_id_fkey; Type: FK CONSTRAINT; Schema: app; Owner: postgres
--

ALTER TABLE ONLY app.customer_wallet_transactions
    ADD CONSTRAINT wallet_transactions_performed_by_user_id_fkey FOREIGN KEY (performed_by_user_id) REFERENCES app.identity_users(id);

ALTER TABLE ONLY app.customer_wallet_transactions
    ADD CONSTRAINT wallet_transactions_staff_id_fkey FOREIGN KEY (staff_id) REFERENCES app.merchant_staff(id);

ALTER TABLE ONLY app.merchant_wallet_transactions
    ADD CONSTRAINT merchant_wallet_transactions_staff_id_fkey FOREIGN KEY (staff_id) REFERENCES app.merchant_staff(id);

-- Completed on 2026-12-03 15:20:41

--
-- PostgreSQL database dump complete
--

\unrestrict 6d5o9WhvcjoUQ3cGtwU0FS87ghlewRHnXddiIIbfHet1kcqcq1HeIF4lOdAZMXj
