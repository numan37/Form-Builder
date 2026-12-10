# Architecture

## Overview

Form-Builder is an application for designing forms, collecting submitted form data, and transferring that data to external systems.

## Components

- **Form Designer:** Creates and manages form definitions and fields.
- **Form Submission:** Validates and submits collected form data.
- **Integration Layer:** Transfers submitted data to external systems.
- **REST Integration:** Sends form data through REST API requests.
- **Kafka Integration:** Publishes form data to Kafka topics.

## Data Flow

1. A user creates a form using the form designer.
2. The form definition is stored and used to render the form.
3. A user submits form data.
4. The application validates the submitted data.
5. The integration layer sends the data to a configured REST endpoint or Kafka topic.

## Integration Design

REST and Kafka integrations should be implemented behind a common integration interface so additional transport mechanisms can be added without changing the form submission workflow.

## Configuration

External integration settings, including REST endpoints and Kafka brokers/topics, should be provided through environment variables or a secure application configuration mechanism.
