FROM python:3.12-slim

RUN apt-get update \
    && apt-get install -y --no-install-recommends ffmpeg libchromaprint-tools \
    && rm -rf /var/lib/apt/lists/* \
    && pip install --no-cache-dir faster-whisper "av<16"

WORKDIR /app
COPY server.py batch.py /app/

EXPOSE 9092

CMD ["python", "-u", "/app/server.py"]
