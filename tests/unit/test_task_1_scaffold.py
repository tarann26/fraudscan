"""Tests for Task 1: Project Scaffold & Docker Infrastructure"""
import os
import json
import subprocess
import yaml
import re

PROJECT_ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))


def load_yaml(path):
    with open(os.path.join(PROJECT_ROOT, path)) as f:
        return yaml.safe_load(f)


def load_text(path):
    with open(os.path.join(PROJECT_ROOT, path)) as f:
        return f.read()


def load_json(path):
    with open(os.path.join(PROJECT_ROOT, path)) as f:
        return json.load(f)


def test_docker_compose_valid():
    """docker-compose config should parse without errors and define all services."""
    compose = load_yaml("docker-compose.yml")
    assert compose is not None
    services = compose.get("services", {})
    assert "postgres" in services
    assert "kafka" in services
    assert "backend" in services
    assert "frontend" in services


def test_postgres_service_has_healthcheck():
    """postgres service must include a healthcheck using pg_isready."""
    compose = load_yaml("docker-compose.yml")
    postgres = compose["services"]["postgres"]
    assert "healthcheck" in postgres, "postgres service missing healthcheck"
    hc = postgres["healthcheck"]
    test_cmd = hc.get("test", "")
    # test can be a string or list
    if isinstance(test_cmd, list):
        test_cmd = " ".join(test_cmd)
    assert "pg_isready" in test_cmd, f"healthcheck should use pg_isready, got: {test_cmd}"


def test_kafka_service_exposes_9092():
    """kafka service must map host port 9092."""
    compose = load_yaml("docker-compose.yml")
    kafka = compose["services"]["kafka"]
    ports = kafka.get("ports", [])
    port_strings = [str(p) for p in ports]
    assert any("9092" in p for p in port_strings), f"kafka should expose 9092, got ports: {ports}"


def test_backend_depends_on_postgres_and_kafka():
    """backend service must declare depends_on for both postgres and kafka."""
    compose = load_yaml("docker-compose.yml")
    backend = compose["services"]["backend"]
    depends = backend.get("depends_on", {})
    # depends_on can be a list or dict
    if isinstance(depends, list):
        dep_names = depends
    else:
        dep_names = list(depends.keys())
    assert "postgres" in dep_names, f"backend should depend on postgres, got: {dep_names}"
    assert "kafka" in dep_names, f"backend should depend on kafka, got: {dep_names}"


def test_application_yml_has_datasource():
    """application.yml must configure spring.datasource.url pointing to postgres."""
    app = load_yaml("backend/src/main/resources/application.yml")
    datasource_url = app["spring"]["datasource"]["url"]
    assert datasource_url is not None
    assert "postgresql" in datasource_url.lower() or "postgres" in datasource_url.lower()
    assert "fraudscan" in datasource_url


def test_application_yml_has_kafka_config():
    """application.yml must configure spring.kafka.bootstrap-servers."""
    app = load_yaml("backend/src/main/resources/application.yml")
    bootstrap = app["spring"]["kafka"]["bootstrap-servers"]
    assert bootstrap is not None
    assert "9092" in str(bootstrap)


def test_scoring_thresholds_present():
    """application.yml must define scoring.repair-cost-threshold and scoring.time-to-claim-days."""
    app = load_yaml("backend/src/main/resources/application.yml")
    scoring = app.get("scoring", {})
    assert "repair-cost-threshold" in scoring, "Missing scoring.repair-cost-threshold"
    assert "time-to-claim-days" in scoring, "Missing scoring.time-to-claim-days"
    assert scoring["repair-cost-threshold"] > 0
    assert scoring["time-to-claim-days"] > 0


def test_pom_has_required_dependencies():
    """pom.xml must include spring-web, spring-data-jpa, spring-kafka, postgresql, spring-boot-test."""
    content = load_text("backend/pom.xml")
    assert "spring-boot-starter-web" in content
    assert "spring-boot-starter-data-jpa" in content
    assert "spring-kafka" in content
    assert "postgresql" in content
    assert "spring-boot-starter-test" in content


def test_frontend_package_json_has_vue3():
    """package.json must list vue at version ^3.x."""
    pkg = load_json("frontend/package.json")
    deps = {**pkg.get("dependencies", {}), **pkg.get("devDependencies", {})}
    assert "vue" in deps, "vue not found in package.json dependencies"
    vue_version = deps["vue"]
    assert vue_version.startswith("^3") or vue_version.startswith("3"), \
        f"Expected vue@^3.x, got {vue_version}"


def test_vite_config_has_proxy():
    """vite.config.js must configure a proxy for /api."""
    content = load_text("frontend/vite.config.js")
    assert "/api" in content, "vite.config.js should configure /api proxy"
    assert "proxy" in content, "vite.config.js should have proxy configuration"
