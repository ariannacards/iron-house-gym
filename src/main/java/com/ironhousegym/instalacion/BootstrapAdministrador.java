package com.ironhousegym.instalacion;

import java.io.Console;

import java.nio.file.*;

import java.security.SecureRandom;

import java.sql.*;

import java.util.*;

import java.util.regex.Pattern;

import com.ironhousegym.validation.PoliticaPassword;

import com.ironhousegym.config.PasswordCompatibleEncoder;

/** CLI explícita; no inicia Spring ni expone rutas web. */

public final class BootstrapAdministrador {

    public record Alta(long id, String temporal) {

        @Override public String toString() { return "Alta[id=" + id + ", temporal=OCULTA]"; }

    }

    public static String claveAleatoria() {

        String alfabeto="ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789!@#%_-";

        SecureRandom azar=new SecureRandom();StringBuilder salida=new StringBuilder();

        for(int i=0;i<20;i++)salida.append(alfabeto.charAt(azar.nextInt(alfabeto.length())));

        return salida.toString();

    }

    @FunctionalInterface
    interface EntregaTemporal {
        void guardar(Alta alta) throws java.io.IOException;
    }

    public static Alta crear(Properties config, char[] claveBase, String nombre, String correo, Path archivo)
            throws SQLException, java.io.IOException {
        Path salida = reservarSalida(archivo);
        boolean[] guardada = {false};
        try {
            return crear(config, claveBase, nombre, correo, alta -> {
                guardarTemporal(salida, alta);
                guardada[0] = true;
            });
        } finally {
            if (claveBase != null) Arrays.fill(claveBase, (char) 0);
            // Una salida completa se conserva incluso si el commit tiene resultado incierto.
            if (!guardada[0]) Files.deleteIfExists(salida);
        }
    }

    static void guardarTemporal(Path salida, Alta alta) throws java.io.IOException {
        byte[] contenido = ("Contraseña temporal: " + alta.temporal() + System.lineSeparator()
            + "Debe cambiarse en el primer acceso. No compartir este archivo." + System.lineSeparator())
            .getBytes(java.nio.charset.StandardCharsets.UTF_8);
        try (var canal = java.nio.channels.FileChannel.open(salida, StandardOpenOption.WRITE)) {
            var buffer = java.nio.ByteBuffer.wrap(contenido);
            while (buffer.hasRemaining()) canal.write(buffer);
            canal.force(true);
        } finally {
            Arrays.fill(contenido, (byte) 0);
        }
    }

    static Alta confirmarAlta(Connection db, Alta alta, EntregaTemporal entrega)
            throws SQLException, java.io.IOException {
        entrega.guardar(alta);
        db.commit();
        return alta;
    }

    static Alta crear(Properties config, char[] claveBase, String nombre, String correo, EntregaTemporal entrega)
            throws SQLException, java.io.IOException {

        if(!Set.of("jdbc.url","jdbc.user","instalacion.marca").containsAll(config.stringPropertyNames()))

            throw new IllegalArgumentException("La configuración solo admite URL, usuario y marca, sin contraseñas.");

        String url=config.getProperty("jdbc.url","");

        var destino=com.ironhousegym.config.EntornoInstalacionSeguro.destino(url,config.getProperty("jdbc.user",""));

        String rol=config.getProperty("jdbc.user","");String marca=config.getProperty("instalacion.marca","");

        if(!marca.matches("IRON_GYM_INSTALL_[a-f0-9]{32}"))throw new IllegalArgumentException("Falta la marca única de instalación.");

        if(nombre==null||!nombre.matches("[\\p{L} .'-]{2,100}"))throw new IllegalArgumentException("Indica un nombre válido.");

        if(correo==null)throw new IllegalArgumentException("Indica el correo del Administrador.");

        correo=correo.trim().toLowerCase(Locale.ROOT);

        if(correo.length()>150||!correo.matches("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}"))throw new IllegalArgumentException("Indica un correo válido.");

        if(claveBase==null||claveBase.length==0)throw new IllegalArgumentException("Falta la clave del rol de base de datos.");

        try(Connection db=DriverManager.getConnection(url,rol,new String(claveBase))) {

            db.setReadOnly(true);

            try(PreparedStatement st=db.prepareStatement("select current_database(),inet_server_port(),current_user,shobj_description(d.oid,'pg_database'),r.rolsuper,r.rolcreatedb,r.rolcreaterole from pg_database d cross join pg_roles r where d.datname=current_database() and r.rolname=current_user");ResultSet r=st.executeQuery()) {

                if(!r.next()||!destino.equals(r.getString(1))||!rol.equals(r.getString(3))||!marca.equals(r.getString(4))||r.getBoolean(5)||r.getBoolean(6)||r.getBoolean(7))

                    throw new IllegalStateException("La identidad o marca no corresponde a la instalación autorizada, o el rol tiene privilegios excesivos.");

            }

            db.setReadOnly(false);db.setAutoCommit(false);

            try {

                try(Statement st=db.createStatement()) {

                    st.execute("lock table usuarios in share row exclusive mode");

                    try(ResultSet r=st.executeQuery("select count(*) from usuarios")) {

                        r.next();if(r.getLong(1)!=0)throw new IllegalStateException("La base ya contiene cuentas. No se crean duplicados ni se restablecen claves.");

                    }

                }

                String temporal;do { temporal=claveAleatoria(); } while(PoliticaPassword.error(temporal)!=null);

                String hash=new PasswordCompatibleEncoder().encode(temporal);long id;

                try(PreparedStatement st=db.prepareStatement("insert into usuarios(codigo,nombre,correo,password,rol,activo,debe_cambiar_password,intentos_fallidos,bloqueado_hasta) values('USR-001',?,?,?,'ADMINISTRADOR',true,true,0,null) returning id")) {

                    st.setString(1,nombre.trim());st.setString(2,correo);st.setString(3,hash);

                    try(ResultSet r=st.executeQuery()){r.next();id=r.getLong(1);}

                }

                try(PreparedStatement st=db.prepareStatement("insert into movimientos(actor,accion,detalle,fecha) values('Instalación inicial','USUARIO_CREADO',?,localtimestamp)")) {

                    st.setString(1,"Primer Administrador #"+id+"; cambio obligatorio de contraseña");st.executeUpdate();

                }

                return confirmarAlta(db, new Alta(id, temporal), entrega);

            } catch(SQLException|java.io.IOException|RuntimeException ex) {
                try { db.rollback(); } catch (SQLException rollback) { ex.addSuppressed(rollback); }
                throw ex;
            }

        } finally {Arrays.fill(claveBase,'\0');}

    }

    static Path reservarSalida(Path salida) throws java.io.IOException {
        Path archivo = salida.toAbsolutePath().normalize();
        if (Files.getFileStore(archivo.getParent()).supportsFileAttributeView("posix")) {
            return Files.createFile(archivo, java.nio.file.attribute.PosixFilePermissions.asFileAttribute(
                java.nio.file.attribute.PosixFilePermissions.fromString("rw-------")));
        }
        if (Files.getFileStore(archivo.getParent()).supportsFileAttributeView("acl")) {
            var owner = archivo.getFileSystem().getUserPrincipalLookupService()
                .lookupPrincipalByName(System.getProperty("user.name"));
            var permiso = java.nio.file.attribute.AclEntry.newBuilder()
                .setType(java.nio.file.attribute.AclEntryType.ALLOW).setPrincipal(owner)
                .setPermissions(java.nio.file.attribute.AclEntryPermission.values()).build();
            java.nio.file.attribute.FileAttribute<java.util.List<java.nio.file.attribute.AclEntry>> atributo =
                new java.nio.file.attribute.FileAttribute<>() {
                    public String name() { return "acl:acl"; }
                    public java.util.List<java.nio.file.attribute.AclEntry> value() { return java.util.List.of(permiso); }
                };
            return Files.createFile(archivo, atributo);
        }
        throw new java.io.IOException("El destino debe admitir permisos privados POSIX o ACL.");
    }
    public static void main(String[] args) throws Exception {
        boolean automatico = args.length == 2 && "--no-interactivo".equals(args[0]);
        if (args.length != 2)
            throw new IllegalArgumentException("Uso: configuracion.properties salida-privada.txt; o --no-interactivo configuracion.properties.");
        Console terminal = System.console();
        if (!automatico && terminal == null)
            throw new IllegalStateException("Se necesita una terminal interactiva; para automatizar usa los secretos documentados.");
        String configPath = automatico ? args[1] : args[0];
        String output = automatico ? System.getenv("IHG_BOOTSTRAP_SALIDA") : args[1];
        if (output == null || output.isBlank()) throw new IllegalArgumentException("Falta la ruta privada de salida.");
        Properties config = new Properties();
        try (var in = Files.newInputStream(Path.of(configPath))) { config.load(in); }
        String nombre = automatico ? System.getenv("IHG_BOOTSTRAP_NOMBRE") : terminal.readLine("Nombre del primer Administrador: ");
        String correo = automatico ? System.getenv("IHG_BOOTSTRAP_CORREO") : terminal.readLine("Correo: ");
        String secreto = automatico ? System.getenv("DB_PASSWORD") : null;
        char[] clave = automatico ? (secreto == null ? null : secreto.toCharArray()) : terminal.readPassword("Contraseña del rol limitado PostgreSQL: ");
        try {
            crear(config, clave, nombre, correo, Path.of(output));
            System.out.println("Primer Administrador creado. Consulta la temporal en el archivo privado indicado. El primer acceso exige cambiarla.");
        } finally {
            if (clave != null) Arrays.fill(clave, (char) 0);
        }
    }
}
