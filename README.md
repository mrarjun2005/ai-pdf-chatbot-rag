[README (1).md](https://github.com/user-attachments/files/36846869/README.1.md)[Uploading README (1).m# PDF Chatbot with Retrieval-Augmented Generation

A Java backend for asking questions about uploaded PDFs. It indexes each document once and reuses the stored embeddings across questions. Spring AI retrieves relevant passages from PostgreSQL and sends them to a local Ollama model to generate an answer.

## How it works

```mermaid
flowchart TD
    A[PDF upload] --> B[Extract text by page]
    B --> C[Split text into chunks]
    C --> D[Embed chunks with nomic-embed-text]
    D --> E[(PostgreSQL with pgvector)]
    F[Question] --> G[Embed the question]
    G --> H[Rank chunks by cosine similarity]
    E --> H
    H --> I[Combine question and retrieved passages]
    I --> J[Generate an answer with Llama 3.2]
```

Each stored chunk carries its filename, page number, chunk index and parent document ID. This makes it possible to trace a search result back to the original page. A similarity score measures how closely a passage matches the question. It does not measure the accuracy of the generated answer.

## Technology

| Component | Role |
| --- | --- |
| Java 27, Spring Boot and Spring Web MVC | REST API and request validation |
| Spring AI | Connects the application to Ollama and pgvector |
| Ollama with `nomic-embed-text` | Generates 768-dimensional embeddings |
| Ollama with `llama3.2:3b` | Generates answers |
| PostgreSQL with pgvector | Stores text, metadata and vectors with an HNSW index |
| Maven Wrapper | Builds and runs the application |

## Run locally

These commands use Windows PowerShell. Install JDK 27, Git, Docker Desktop and Ollama. Start Docker Desktop and Ollama before continuing.

### 1. Clone the project and download the models

```powershell
git clone https://github.com/mrarjun2005/ai-pdf-chatbot-rag.git
cd ai-pdf-chatbot-rag
ollama pull nomic-embed-text
ollama pull llama3.2:3b
```

### 2. Start PostgreSQL

For a new database, run the following commands in the project folder. Choose a local database password when prompted. The named volume keeps the database across container restarts.

```powershell
$env:DB_PASSWORD = [System.Net.NetworkCredential]::new('', (Read-Host 'Database password' -AsSecureString)).Password
$env:POSTGRES_PASSWORD = $env:DB_PASSWORD
docker run -d --name pdfchatbot-db -p 127.0.0.1:5432:5432 -e POSTGRES_DB=pdfchatbot -e POSTGRES_PASSWORD -v pdfchatbot-data:/var/lib/postgresql/data pgvector/pgvector:pg16
docker exec pdfchatbot-db pg_isready -U postgres -d pdfchatbot
```

Wait for `accepting connections`. If the database is still starting, repeat the last command. If you already have this container, start it with `docker start pdfchatbot-db` and set `DB_PASSWORD` to its existing password.

### 3. Run the application

Check the connection settings in `src/main/resources/application.properties`. Keep the password in the environment.

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/pdfchatbot
spring.datasource.username=postgres
spring.datasource.password=${DB_PASSWORD}
spring.ai.vectorstore.pgvector.initialize-schema=true
```

Start Spring Boot in the same PowerShell window so it inherits the password.

```powershell
.\mvnw.cmd spring-boot:run
```

The API runs at `http://localhost:8080`. Ollama listens on port `11434`. When running from IntelliJ IDEA, set `DB_PASSWORD` in the run configuration for `AichatApplication`.

## Try it in Postman

1. Choose a PDF with selectable text. For a reproducible test, create a one-page PDF containing the sentence “The library opens at 8 AM on weekdays.”
2. Open `src/main/java/com/example/aichat/controller/PdfController.java`. Combine any class-level request mapping with the upload method's mapping to get the upload path.
3. Send a POST request to that path on `http://localhost:8080`. Under **Body → form-data**, use the upload parameter name from the controller, set its type to **File**, and select the PDF.
4. After upload, check that the document was indexed by running this command in a second terminal.

```powershell
docker exec pdfchatbot-db psql -U postgres -d pdfchatbot -c "SELECT metadata->>'file_name' AS file_name, COUNT(*) AS chunks FROM vector_store GROUP BY 1;"
```

For the question endpoint, send a plain-text request body. In Postman select **Body → raw → Text**.

```http
POST /ask HTTP/1.1
Host: localhost:8080
Content-Type: text/plain

What time does the library open on weekdays?
```

The expected answer for the sample PDF is **8 AM**. Compare the response with the source page to check grounding. A blank question should return `400 Bad Request`.

## Limitations

- PDF extraction depends on readable text. Scanned pages may require OCR first.
- Repeated uploads can create duplicate chunks.
- Retrieval can return irrelevant passages. Verify important answers against the original PDF.
d…]()
