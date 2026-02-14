#!/bin/bash
# SDK Generation Script for Platform API
# Generates client SDKs from OpenAPI specification

set -e  # Exit on error

API_URL="${API_URL:-http://localhost:8080/v3/api-docs}"
OUTPUT_DIR="${OUTPUT_DIR:-./generated-sdks}"
VERSION="${VERSION:-1.0.0}"

echo "=== Platform SDK Generator ==="
echo "API URL: $API_URL"
echo "Output Directory: $OUTPUT_DIR"
echo "Version: $VERSION"
echo ""

# Create output directory
mkdir -p "$OUTPUT_DIR"

# Check if openapi-generator-cli is available
if ! command -v npx &> /dev/null; then
    echo "Error: npx not found. Please install Node.js and npm."
    exit 1
fi

# Generate TypeScript/Axios SDK
echo "[1/4] Generating TypeScript (Axios) SDK..."
npx --yes @openapitools/openapi-generator-cli generate \
  -i "$API_URL" \
  -g typescript-axios \
  -o "$OUTPUT_DIR/typescript" \
  --additional-properties=npmName=@platform/sdk,npmVersion=$VERSION,supportsES6=true,withInterfaces=true \
  --skip-validate-spec \
  || echo "Warning: TypeScript SDK generation failed"

# Generate Python SDK
echo "[2/4] Generating Python SDK..."
npx --yes @openapitools/openapi-generator-cli generate \
  -i "$API_URL" \
  -g python \
  -o "$OUTPUT_DIR/python" \
  --additional-properties=packageName=platform_sdk,packageVersion=$VERSION,projectName=platform-sdk \
  --skip-validate-spec \
  || echo "Warning: Python SDK generation failed"

# Generate Java SDK
echo "[3/4] Generating Java SDK..."
npx --yes @openapitools/openapi-generator-cli generate \
  -i "$API_URL" \
  -g java \
  -o "$OUTPUT_DIR/java" \
  --additional-properties=groupId=com.platform,artifactId=platform-sdk,artifactVersion=$VERSION,java8=false,dateLibrary=java8 \
  --skip-validate-spec \
  || echo "Warning: Java SDK generation failed"

# Generate C# SDK
echo "[4/4] Generating C# SDK..."
npx --yes @openapitools/openapi-generator-cli generate \
  -i "$API_URL" \
  -g csharp \
  -o "$OUTPUT_DIR/csharp" \
  --additional-properties=packageName=Platform.SDK,packageVersion=$VERSION,targetFramework=net6.0 \
  --skip-validate-spec \
  || echo "Warning: C# SDK generation failed"

# Create ZIP archives for each SDK
echo ""
echo "Creating ZIP archives..."
cd "$OUTPUT_DIR"

if [ -d "typescript" ]; then
    zip -rq typescript-sdk.zip typescript/
    echo "  ✓ typescript-sdk.zip"
fi

if [ -d "python" ]; then
    zip -rq python-sdk.zip python/
    echo "  ✓ python-sdk.zip"
fi

if [ -d "java" ]; then
    zip -rq java-sdk.zip java/
    echo "  ✓ java-sdk.zip"
fi

if [ -d "csharp" ]; then
    zip -rq csharp-sdk.zip csharp/
    echo "  ✓ csharp-sdk.zip"
fi

cd - > /dev/null

echo ""
echo "=== SDK Generation Complete ==="
echo "SDKs available in: $OUTPUT_DIR"
echo ""
echo "Available ZIP files:"
ls -lh "$OUTPUT_DIR"/*.zip 2>/dev/null || echo "No ZIP files created"
