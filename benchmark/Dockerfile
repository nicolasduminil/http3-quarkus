ARG DEBIAN_VERSION=trixie-slim

FROM debian:${DEBIAN_VERSION} AS build
ARG OPENSSL_VERSION=3.6.5
ARG NGHTTP3_VERSION=1.19.0
ARG NGTCP2_VERSION=1.26.0
ARG NGHTTP2_VERSION=1.71.0
ARG CURL_VERSION=8.23.0
ENV PREFIX=/opt/bench
ENV PKG_CONFIG_PATH=/opt/bench/lib/pkgconfig
ENV LDFLAGS="-Wl,-rpath,/opt/bench/lib"
RUN apt-get update && apt-get install -y --no-install-recommends \
      build-essential pkg-config ca-certificates wget xz-utils bzip2 perl \
      libev-dev libc-ares-dev zlib1g-dev \
    && rm -rf /var/lib/apt/lists/*
WORKDIR /src

RUN wget -q https://github.com/openssl/openssl/releases/download/openssl-${OPENSSL_VERSION}/openssl-${OPENSSL_VERSION}.tar.gz \
    && tar xf openssl-${OPENSSL_VERSION}.tar.gz && cd openssl-${OPENSSL_VERSION} \
    && ./config --prefix=${PREFIX} --libdir=lib no-docs \
    && make -j"$(nproc)" && make install_sw

RUN wget -q https://github.com/ngtcp2/nghttp3/releases/download/v${NGHTTP3_VERSION}/nghttp3-${NGHTTP3_VERSION}.tar.xz \
    && tar xf nghttp3-${NGHTTP3_VERSION}.tar.xz && cd nghttp3-${NGHTTP3_VERSION} \
    && ./configure --prefix=${PREFIX} --enable-lib-only \
    && make -j"$(nproc)" && make install

RUN wget -q https://github.com/ngtcp2/ngtcp2/releases/download/v${NGTCP2_VERSION}/ngtcp2-${NGTCP2_VERSION}.tar.xz \
    && tar xf ngtcp2-${NGTCP2_VERSION}.tar.xz && cd ngtcp2-${NGTCP2_VERSION} \
    && ./configure --prefix=${PREFIX} --enable-lib-only --with-openssl --without-libev \
    && make -j"$(nproc)" && make install

RUN wget -q https://github.com/nghttp2/nghttp2/releases/download/v${NGHTTP2_VERSION}/nghttp2-${NGHTTP2_VERSION}.tar.xz \
    && tar xf nghttp2-${NGHTTP2_VERSION}.tar.xz && cd nghttp2-${NGHTTP2_VERSION} \
    && ./configure --prefix=${PREFIX} --enable-app --enable-http3 \
    && make -j"$(nproc)" && make install

RUN wget -q https://github.com/curl/curl/releases/download/curl-$(echo ${CURL_VERSION} | tr . _)/curl-${CURL_VERSION}.tar.xz \
    && tar xf curl-${CURL_VERSION}.tar.xz && cd curl-${CURL_VERSION} \
    && ./configure --prefix=${PREFIX} --with-openssl=${PREFIX} --with-ngtcp2=${PREFIX} \
         --with-nghttp3=${PREFIX} --with-nghttp2=${PREFIX} --without-libpsl \
         --enable-ssls-export \
    && make -j"$(nproc)" && make install

RUN ${PREFIX}/bin/curl -V | tee /tmp/curl-version \
    && grep -q HTTP3 /tmp/curl-version \
    && (grep -q EarlyData /tmp/curl-version && echo "curl -V lists EarlyData" || echo "curl -V does not list EarlyData") \
    && ${PREFIX}/bin/curl --help tls | grep -- '--tls-earlydata' \
    && ${PREFIX}/bin/curl --help tls | grep -- '--ssl-sessions' \
    && ${PREFIX}/bin/h2load --version | tee /tmp/h2load-version \
    && ${PREFIX}/bin/h2load --help | grep -q -- '--alpn-list' \
    && ${PREFIX}/bin/h2load --help | grep -q 'h3'

FROM debian:${DEBIAN_VERSION}
RUN apt-get update && apt-get install -y --no-install-recommends \
      iproute2 jq ca-certificates libev4t64 libc-ares2 zlib1g \
    && rm -rf /var/lib/apt/lists/*
COPY --from=build /opt/bench /opt/bench
ENV PATH=/opt/bench/bin:${PATH}
RUN curl -V | grep -q HTTP3 && h2load --version
WORKDIR /benchmark
CMD ["sleep", "infinity"]
