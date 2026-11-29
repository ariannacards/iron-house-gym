package com.ironhousegym.instalacion;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.nio.file.attribute.*;
import java.sql.Connection;
import java.sql.SQLException;
import java.io.IOException;
import static org.mockito.Mockito.*;

class BootstrapAdministradorTest {
    @TempDir Path carpeta;

    @Test void reservaPrivadaSinSobrescribir() throws Exception {
        Path archivo = BootstrapAdministrador.reservarSalida(carpeta.resolve("temporal.txt"));
        assertTrue(Files.exists(archivo));
        assertThrows(FileAlreadyExistsException.class,
            () -> BootstrapAdministrador.reservarSalida(archivo));
        if (Files.getFileStore(archivo).supportsFileAttributeView("posix")) {
            assertEquals(PosixFilePermissions.fromString("rw-------"), Files.getPosixFilePermissions(archivo));
        } else {
            var acl = Files.getFileAttributeView(archivo, AclFileAttributeView.class).getAcl();
            assertEquals(1, acl.size());
            assertEquals(AclEntryType.ALLOW, acl.getFirst().type());
            assertEquals(Files.getOwner(archivo), acl.getFirst().principal());
        }
    }

    @Test void noPublicaTemporalEnToString() {
        assertFalse(new BootstrapAdministrador.Alta(1L, "secreto-sintetico").toString().contains("secreto-sintetico"));
    }

    @Test void exigeOperacionExplicita() {
        assertThrows(IllegalArgumentException.class, () -> BootstrapAdministrador.main(new String[0]));
    }

    @Test void falloRealDeEscrituraImpideCommit() throws Exception {
        Connection db = mock(Connection.class);
        var alta = new BootstrapAdministrador.Alta(1L, "temporal-sintetica");
        // Un directorio no puede abrirse como archivo de salida.
        assertThrows(IOException.class, () -> BootstrapAdministrador.confirmarAlta(db, alta,
            valor -> BootstrapAdministrador.guardarTemporal(carpeta, valor)));
        verify(db, never()).commit();
    }

    @Test void archivoCompletoYCerradoAntesDelCommit() throws Exception {
        Connection db = mock(Connection.class);
        Path archivo = BootstrapAdministrador.reservarSalida(carpeta.resolve("salida.txt"));
        var alta = new BootstrapAdministrador.Alta(1L, "temporal-sintetica");
        doAnswer(invocacion -> {
            assertTrue(Files.readString(archivo).contains(alta.temporal()));
            // La escritura síncrona ya terminó cuando se solicita el commit.
            return null;
        }).when(db).commit();
        assertSame(alta, BootstrapAdministrador.confirmarAlta(db, alta,
            valor -> BootstrapAdministrador.guardarTemporal(archivo, valor)));
        verify(db).commit();
    }

    @Test void commitInciertoConservaTemporalRecuperable() throws Exception {
        Connection db = mock(Connection.class);
        Path archivo = BootstrapAdministrador.reservarSalida(carpeta.resolve("salida.txt"));
        var alta = new BootstrapAdministrador.Alta(1L, "temporal-sintetica");
        doThrow(new SQLException("Conexión perdida durante commit")).when(db).commit();
        assertThrows(SQLException.class, () -> BootstrapAdministrador.confirmarAlta(db, alta,
            valor -> BootstrapAdministrador.guardarTemporal(archivo, valor)));
        assertTrue(Files.readString(archivo).contains(alta.temporal()));
    }
}
