import os

def start(data_dir, session_secret):
    os.environ["NOVA_DATA_DIR"] = data_dir
    from core.web_app import start_server
    return start_server(session_secret)

def stop():
    from core.web_app import stop_server
    stop_server()
