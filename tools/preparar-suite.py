"""Preparación OPCIONAL de la suite PostgreSQL. Nunca ejecutar sobre una base del aplicativo.
Requiere Python 3 estándar, JDK 21, psql en PATH y mvnw clean package previo.
La base vacía y dos roles deben haber sido creados por el DBA; no crea ni elimina bases/roles.
"""
from pathlib import Path
import os,re,subprocess,tempfile,zipfile,getpass,uuid
R=Path(__file__).resolve().parents[1]
db=os.environ['TEST_DB_NAME'];app=os.environ['TEST_DB_USERNAME'];owner=os.environ['TEST_DBA_USER']
host=os.environ.get('TEST_DB_HOST','127.0.0.1');port=os.environ.get('TEST_DB_PORT','5432')
assert re.fullmatch(r'ihg_test_[a-z0-9_]+',db) and re.fullmatch(r'ihg_test_[a-z0-9_]+',app)
assert re.fullmatch(r'[a-z][a-z0-9_]*',owner) and host in ['127.0.0.1','localhost'] and port.isdigit()
env=dict(os.environ);env['PGPASSWORD']=os.environ.get('TEST_DBA_PASSWORD') or getpass.getpass('Contraseña del propietario de la base DESECHABLE: ')
env.pop('PGOPTIONS',None)
def run(args,**kw):
 p=subprocess.run(args,env=env,capture_output=True,**kw)
 if p.returncode:raise RuntimeError('Falló la preparación; no limpiar ni recrear automáticamente. Revisar el destino privado.')
 return p.stdout
def sql(q):
 return run(['psql','-X','-w','-h',host,'-p',port,'-U',owner,'-d',db,'-At','-v','ON_ERROR_STOP=1'],input=q,text=True,encoding='utf-8').strip()
assert (R/'target/iron-house-gym.jar').is_file(), 'Compila primero con mvnw clean package; no se altera la base si falta el JAR.'
assert sql('select current_database()')==db
assert sql("select count(*) from information_schema.tables where table_schema='public' and table_type='BASE TABLE'")=='0','La base ya contiene tablas; detenerse'
schema=(R/'database/01_estructura.sql').read_text(encoding='utf-8');triggers=re.findall(r'^CREATE TRIGGER .*?;',schema,re.M);assert len(triggers)==2
with tempfile.TemporaryDirectory(prefix='ihg-test-setup-') as carpeta:
 t=Path(carpeta);initial=schema
 for tr in triggers:initial=initial.replace(tr,'-- Se instala exactamente después del fixture histórico.')
 (t/'initial.sql').write_text(initial,encoding='utf-8')
 run(['psql','-X','-w','-h',host,'-p',port,'-U',owner,'-d',db,'-v','ON_ERROR_STOP=1','-f',str(t/'initial.sql')])
 with zipfile.ZipFile(R/'target/iron-house-gym.jar') as z:
  lib=next(n for n in z.namelist() if '/spring-security-crypto-' in n);(t/'crypto.jar').write_bytes(z.read(lib))
 java=t/'HashFixture.java';java.write_text('class HashFixture {public static void main(String[] a){System.out.print(org.springframework.security.crypto.bcrypt.BCrypt.hashpw(java.util.UUID.randomUUID().toString(),org.springframework.security.crypto.bcrypt.BCrypt.gensalt(12)));}}',encoding='utf-8')
 h=run(['java','-cp',str(t/'crypto.jar'),str(java)],text=True,encoding='utf-8').strip();assert len(h)==60
 ids={}
 for role in ['ADMINISTRADOR','RECEPCION','ENTRENADOR','CLIENTE']:
  ids[role]=int(sql("insert into usuarios(activo,codigo,correo,debe_cambiar_password,intentos_fallidos,nombre,password,rol) values(false,'LEG-"+role+"','leg-"+role.lower()+"@fixture.invalid',false,0,'Fixture histórico "+role+"','"+h+"','"+role+"') returning id;").splitlines()[0])
 plan=int(sql("insert into tipos_membresia(id,activo,duracion_dias,nombre,precio) values(nextval('tipos_membresia_seq'),false,30,'Plan legado desechable',100) returning id;").splitlines()[0])
 mem=int(sql(f"insert into membresias(estado,fecha_inicio,fecha_registro,fecha_vencimiento,cliente_id,tipo_membresia_id,codigo,entrenador_id) values('DADA_DE_BAJA',current_date-60,current_date-60,current_date-31,{ids['CLIENTE']},{plan},'LEG-MEM',{ids['ENTRENADOR']}) returning id;").splitlines()[0])
 sql(f"insert into solicitudes_baja(estado,fecha_solicitud,motivo,membresia_id,solicitado_por,codigo,fecha_decision,fecha_registro,decidida_por,registrada_por) values('RECHAZADA',current_date-50,'Fixture anterior al alcance operativo',{mem},{ids['RECEPCION']},'LEG-HIST-BAJA',current_date-49,current_date-50,{ids['ADMINISTRADOR']},{ids['RECEPCION']});")
 for tr in triggers:sql(tr)
 sql(f'REVOKE CONNECT ON DATABASE {db} FROM PUBLIC; GRANT CONNECT ON DATABASE {db} TO {app}; GRANT USAGE ON SCHEMA public TO {app}; GRANT SELECT,INSERT,UPDATE,DELETE ON ALL TABLES IN SCHEMA public TO {app}; GRANT USAGE,SELECT ON ALL SEQUENCES IN SCHEMA public TO {app};')
assert sql("select count(*) from pg_trigger where not tgisinternal")=='2'
print('Suite preparada: 14 tablas, 7 filas sintéticas necesarias, cuentas inactivas sin claves conocidas y 2 disparadores exactos. No usar esta base para instalar el aplicativo.')

