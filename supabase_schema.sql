-- Run this complete SQL in Supabase Dashboard -> SQL Editor

CREATE TABLE IF NOT EXISTS public.users (
    email TEXT PRIMARY KEY,
    plan TEXT NOT NULL DEFAULT '1_MOBILE',
    is_pro BOOLEAN NOT NULL DEFAULT false,
    is_blocked BOOLEAN NOT NULL DEFAULT false,
    is_admin BOOLEAN NOT NULL DEFAULT false,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS public.devices (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    email TEXT NOT NULL,
    device_id TEXT NOT NULL,
    plan TEXT NOT NULL DEFAULT '1_MOBILE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (email, device_id)
);

CREATE TABLE IF NOT EXISTS public.payment_requests (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    email TEXT NOT NULL,
    device_id TEXT NOT NULL,
    plan TEXT NOT NULL,
    amount_pkr INTEGER NOT NULL,
    payment_method TEXT NOT NULL,
    sender_number TEXT NOT NULL,
    trx_id TEXT NOT NULL,
    status TEXT NOT NULL DEFAULT 'pending',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- Helper function (SECURITY DEFINER avoids recursive RLS lookup on users)
CREATE OR REPLACE FUNCTION public.is_admin_user()
RETURNS BOOLEAN
LANGUAGE sql
SECURITY DEFINER
STABLE
AS $$
  SELECT EXISTS (
    SELECT 1 FROM public.users
    WHERE LOWER(email) = LOWER(auth.jwt() ->> 'email')
      AND is_admin = true
  );
$$;

ALTER TABLE public.users ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.devices ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.payment_requests ENABLE ROW LEVEL SECURITY;

-- USERS policies
DROP POLICY IF EXISTS "Users read own profile" ON public.users;
CREATE POLICY "Users read own profile" ON public.users
    FOR SELECT USING (LOWER(auth.jwt() ->> 'email') = LOWER(email) OR public.is_admin_user());

DROP POLICY IF EXISTS "Users insert own initial profile" ON public.users;
CREATE POLICY "Users insert own initial profile" ON public.users
    FOR INSERT WITH CHECK (
        LOWER(auth.jwt() ->> 'email') = LOWER(email)
        AND is_pro = false
        AND is_admin = false
        AND is_blocked = false
    );

DROP POLICY IF EXISTS "Admin manage all users" ON public.users;
CREATE POLICY "Admin manage all users" ON public.users
    FOR ALL USING (public.is_admin_user())
    WITH CHECK (public.is_admin_user());

-- DEVICES policies
DROP POLICY IF EXISTS "Users read own devices" ON public.devices;
CREATE POLICY "Users read own devices" ON public.devices
    FOR SELECT USING (LOWER(auth.jwt() ->> 'email') = LOWER(email) OR public.is_admin_user());

DROP POLICY IF EXISTS "Users insert own devices" ON public.devices;
CREATE POLICY "Users insert own devices" ON public.devices
    FOR INSERT WITH CHECK (LOWER(auth.jwt() ->> 'email') = LOWER(email) OR public.is_admin_user());

DROP POLICY IF EXISTS "Users delete own devices" ON public.devices;
CREATE POLICY "Users delete own devices" ON public.devices
    FOR DELETE USING (LOWER(auth.jwt() ->> 'email') = LOWER(email) OR public.is_admin_user());

-- PAYMENT REQUESTS policies
DROP POLICY IF EXISTS "Users insert own payment_requests" ON public.payment_requests;
CREATE POLICY "Users insert own payment_requests" ON public.payment_requests
    FOR INSERT WITH CHECK (LOWER(auth.jwt() ->> 'email') = LOWER(email) OR public.is_admin_user());

DROP POLICY IF EXISTS "Users read own payment_requests" ON public.payment_requests;
CREATE POLICY "Users read own payment_requests" ON public.payment_requests
    FOR SELECT USING (LOWER(auth.jwt() ->> 'email') = LOWER(email) OR public.is_admin_user());

DROP POLICY IF EXISTS "Admin update payment_requests" ON public.payment_requests;
CREATE POLICY "Admin update payment_requests" ON public.payment_requests
    FOR UPDATE USING (public.is_admin_user())
    WITH CHECK (public.is_admin_user());

-- Admin direct password reset helper (verifies caller is Admin via JWT + is_admin_user())
CREATE OR REPLACE FUNCTION public.admin_reset_user_password(
    target_email TEXT,
    new_password TEXT
)
RETURNS BOOLEAN
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public, extensions
AS $$
DECLARE
    updated_count INTEGER := 0;
BEGIN
    IF NOT public.is_admin_user() THEN
        RAISE EXCEPTION 'Unauthorized: Admin access required';
    END IF;

    IF length(trim(new_password)) < 6 THEN
        RAISE EXCEPTION 'Password must be at least 6 characters';
    END IF;

    UPDATE auth.users
    SET encrypted_password = crypt(new_password, gen_salt('bf')),
        updated_at = now()
    WHERE LOWER(email) = LOWER(trim(target_email));

    GET DIAGNOSTICS updated_count = ROW_COUNT;
    IF updated_count = 0 THEN
        RAISE EXCEPTION 'User not found in Auth: %', target_email;
    END IF;

    RETURN true;
END;
$$;

REVOKE ALL ON FUNCTION public.admin_reset_user_password(TEXT, TEXT) FROM PUBLIC;
GRANT EXECUTE ON FUNCTION public.admin_reset_user_password(TEXT, TEXT) TO authenticated;

-- IMPORTANT: After creating your Admin user in Supabase Auth (Email + Password),
-- promote that email to Admin by running:
-- INSERT INTO public.users (email, plan, is_pro, is_admin)
-- VALUES ('your-admin-email@example.com', '4_MOBILE', true, true)
-- ON CONFLICT (email) DO UPDATE SET is_admin = true, is_pro = true;
