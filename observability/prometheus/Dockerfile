FROM prom/prometheus:v3.17.0

COPY prometheus.yml slo-rules.yml slo-rules.test.yml /etc/prometheus/

# A wrong configuration or a failing alert test fails the image build, so CI catches it before a deployment
RUN promtool check config /etc/prometheus/prometheus.yml && promtool test rules /etc/prometheus/slo-rules.test.yml
