import psycopg2
from psycopg2.extras import RealDictCursor
from psycopg2.pool import SimpleConnectionPool
import logging
from config import config

logger = logging.getLogger(__name__)

db_pool = None

def init_db():
    global db_pool
    try:
        db_pool = SimpleConnectionPool(
            minconn=1,
            maxconn=10,
            host=config.DB_HOST,
            port=config.DB_PORT,
            dbname=config.DB_NAME,
            user=config.DB_USER,
            password=config.DB_PASSWORD,
            sslmode="require"
        )
        logger.info("✅ PostgreSQL Database connection pool initialized successfully.")
    except Exception as e:
        logger.error(f"❌ Database connection error: {e}")
        db_pool = None

def get_db():
    if db_pool is None:
        init_db()
    conn = db_pool.getconn()
    try:
        yield conn
    finally:
        db_pool.putconn(conn)

def _get_connection():
    global db_pool
    if db_pool is None:
        init_db()
    try:
        conn = db_pool.getconn()
        if conn.closed:
            try:
                db_pool.putconn(conn, close=True)
            except Exception:
                pass
            init_db()
            conn = db_pool.getconn()
        return conn
    except Exception as e:
        logger.warning(f"⚠️ Error obtaining connection from pool, re-initializing: {e}")
        init_db()
        return db_pool.getconn()

def execute_query(query: str, params: tuple = None, fetch_one: bool = False, fetch_all: bool = False, retry: int = 1):
    for attempt in range(retry + 1):
        conn = _get_connection()
        try:
            with conn.cursor(cursor_factory=RealDictCursor) as cur:
                cur.execute(f"SET search_path TO {config.DB_SCHEMA}, public;")
                cur.execute(query, params)
                if fetch_one:
                    res = cur.fetchone()
                    conn.commit()
                    return res
                if fetch_all:
                    res = cur.fetchall()
                    conn.commit()
                    return res
                conn.commit()
                return None
        except (psycopg2.InterfaceError, psycopg2.OperationalError) as e:
            try:
                conn.rollback()
            except Exception:
                pass
            try:
                db_pool.putconn(conn, close=True)
            except Exception:
                pass
            if attempt < retry:
                logger.warning(f"⚠️ Reconnecting to DB after connection error: {e}")
                init_db()
                continue
            logger.error(f"❌ SQL Execution Error (Connection lost): {e}")
            raise e
        except Exception as e:
            try:
                conn.rollback()
            except Exception:
                pass
            logger.error(f"❌ SQL Execution Error: {e}")
            raise e
        finally:
            if not conn.closed:
                try:
                    db_pool.putconn(conn)
                except Exception:
                    pass
