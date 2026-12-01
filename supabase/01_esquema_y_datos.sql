-- =====================================================================
-- PelucheMania · Esquema, seguridad (RLS), función de pedido y datos
-- Pégalo completo en Supabase > SQL Editor > New query > Run
-- =====================================================================

-- ---------- Tablas ----------
create table if not exists public.categorias (
    id     bigint generated always as identity primary key,
    nombre text not null unique
);

create table if not exists public.productos (
    id           bigint generated always as identity primary key,
    nombre       text not null,
    descripcion  text,
    franquicia   text,
    tamano       text,
    precio       numeric(10,2) not null check (precio >= 0),
    existencias  int not null default 0 check (existencias >= 0),
    imagen_url   text,
    categoria_id bigint references public.categorias(id),
    en_oferta    boolean not null default false,
    created_at   timestamptz not null default now()
);

create table if not exists public.perfiles (
    id       uuid primary key references auth.users(id) on delete cascade,
    nombre   text,
    telefono text,
    rol      text not null default 'cliente'
);

create table if not exists public.pedidos (
    id          bigint generated always as identity primary key,
    user_id     uuid not null default auth.uid() references auth.users(id),
    total       numeric(10,2) not null default 0,
    direccion   text not null,
    metodo_pago text not null check (metodo_pago in ('contra_entrega','transferencia')),
    estado      text not null default 'pendiente'
                check (estado in ('pendiente','en_preparacion','enviado','entregado')),
    created_at  timestamptz not null default now()
);

create table if not exists public.detalle_pedido (
    id              bigint generated always as identity primary key,
    pedido_id       bigint not null references public.pedidos(id) on delete cascade,
    producto_id     bigint not null references public.productos(id),
    cantidad        int not null check (cantidad > 0),
    precio_unitario numeric(10,2) not null
);

-- ---------- Perfil automático al registrarse ----------
create or replace function public.crear_perfil()
returns trigger language plpgsql security definer set search_path = public as $$
begin
    insert into public.perfiles (id, nombre, telefono)
    values (new.id, new.raw_user_meta_data->>'nombre', new.raw_user_meta_data->>'telefono');
    return new;
end;
$$;

drop trigger if exists on_auth_user_created on auth.users;
create trigger on_auth_user_created
    after insert on auth.users
    for each row execute function public.crear_perfil();

-- ---------- Seguridad por fila (RLS) ----------
alter table public.categorias     enable row level security;
alter table public.productos      enable row level security;
alter table public.perfiles       enable row level security;
alter table public.pedidos        enable row level security;
alter table public.detalle_pedido enable row level security;

create policy "catalogo publico (categorias)" on public.categorias
    for select using (true);
create policy "catalogo publico (productos)" on public.productos
    for select using (true);
create policy "ver mi perfil" on public.perfiles
    for select to authenticated using (auth.uid() = id);
create policy "editar mi perfil" on public.perfiles
    for update to authenticated using (auth.uid() = id);
create policy "ver mis pedidos" on public.pedidos
    for select to authenticated using (user_id = auth.uid());
create policy "ver mi detalle de pedido" on public.detalle_pedido
    for select to authenticated using (
        exists (select 1 from public.pedidos p where p.id = pedido_id and p.user_id = auth.uid())
    );

-- ---------- Crear pedido (atómico: valida existencias, toma el precio de la BD y descuenta) ----------
create or replace function public.crear_pedido(p_direccion text, p_metodo_pago text, p_items jsonb)
returns bigint language plpgsql security definer set search_path = public as $$
declare
    v_pedido bigint;
    v_total  numeric(10,2) := 0;
    v_item   jsonb;
    v_prod   public.productos%rowtype;
    v_cant   int;
begin
    if auth.uid() is null then
        raise exception 'Debes iniciar sesión';
    end if;
    if p_items is null or jsonb_array_length(p_items) = 0 then
        raise exception 'El carrito está vacío';
    end if;

    insert into public.pedidos (user_id, total, direccion, metodo_pago)
    values (auth.uid(), 0, p_direccion, p_metodo_pago)
    returning id into v_pedido;

    for v_item in select * from jsonb_array_elements(p_items) loop
        v_cant := (v_item->>'cantidad')::int;

        select * into v_prod from public.productos
        where id = (v_item->>'producto_id')::bigint for update;

        if not found then
            raise exception 'Producto no encontrado';
        end if;
        if v_cant <= 0 or v_prod.existencias < v_cant then
            raise exception 'Sin existencias suficientes de %', v_prod.nombre;
        end if;

        update public.productos set existencias = existencias - v_cant where id = v_prod.id;

        insert into public.detalle_pedido (pedido_id, producto_id, cantidad, precio_unitario)
        values (v_pedido, v_prod.id, v_cant, v_prod.precio);

        v_total := v_total + v_prod.precio * v_cant;
    end loop;

    update public.pedidos set total = v_total where id = v_pedido;
    return v_pedido;
end;
$$;

revoke all on function public.crear_pedido(text, text, jsonb) from public, anon;
grant execute on function public.crear_pedido(text, text, jsonb) to authenticated;

-- ---------- Datos de ejemplo ----------
insert into public.categorias (nombre) values ('Series'), ('Videojuegos'), ('Animes')
on conflict (nombre) do nothing;

insert into public.productos (nombre, descripcion, franquicia, tamano, precio, existencias, imagen_url, categoria_id, en_oferta) values
('Pikachu clásico',   'Peluche suave de Pikachu con mejillas bordadas.',        'Pokémon',          '25 cm', 299.00, 15, 'https://placehold.co/600x600/png?text=Pikachu',  (select id from public.categorias where nombre='Animes'),      true),
('Totoro grande',     'Totoro gigante, ideal para abrazar y coleccionar.',      'Studio Ghibli',    '45 cm', 459.00,  8, 'https://placehold.co/600x600/png?text=Totoro',   (select id from public.categorias where nombre='Animes'),      false),
('Chopper',           'Chopper en su forma básica con sombrero rosa.',          'One Piece',        '30 cm', 329.00, 12, 'https://placehold.co/600x600/png?text=Chopper',  (select id from public.categorias where nombre='Animes'),      false),
('Creeper',           'Peluche del Creeper de Minecraft, tela verde pixelada.', 'Minecraft',        '28 cm', 349.00, 20, 'https://placehold.co/600x600/png?text=Creeper',  (select id from public.categorias where nombre='Videojuegos'), false),
('Sonic',             'Sonic en pose clásica con zapatos rojos.',               'Sonic',            '30 cm', 379.00,  6, 'https://placehold.co/600x600/png?text=Sonic',    (select id from public.categorias where nombre='Videojuegos'), true),
('Kirby',             'Kirby redondito y esponjoso.',                           'Kirby',            '20 cm', 259.00, 25, 'https://placehold.co/600x600/png?text=Kirby',    (select id from public.categorias where nombre='Videojuegos'), false),
('Grogu',             'El Niño con sus grandes orejas y túnica.',               'The Mandalorian',  '25 cm', 399.00, 10, 'https://placehold.co/600x600/png?text=Grogu',    (select id from public.categorias where nombre='Series'),      false),
('Demogorgon',        'Peluche de criatura con pétalos desmontables.',          'Stranger Things', '35 cm', 429.00,  0, 'https://placehold.co/600x600/png?text=Demogorgon',(select id from public.categorias where nombre='Series'),      false),
('Gatito Kawaii','Gatito de peluche edición coleccionista.',             'Serie original',   '22 cm', 219.00, 18, 'https://placehold.co/600x600/png?text=Peluche',  (select id from public.categorias where nombre='Series'),      true);
