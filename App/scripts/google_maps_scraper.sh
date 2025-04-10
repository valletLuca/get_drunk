#!/bin/bash
# google_maps_scraper.sh - A simple script to scrape bar images from Google Maps

# Usage: ./google_maps_scraper.sh "Bar Name" latitude longitude [debug]

# Check for required commands
command -v curl >/dev/null 2>&1 || { echo "curl is required but not installed"; exit 1; }
command -v grep >/dev/null 2>&1 || { echo "grep is required but not installed"; exit 1; }
command -v sed >/dev/null 2>&1 || { echo "sed is required but not installed"; exit 1; }

# Get arguments
BAR_NAME="$1"
LATITUDE="$2"
LONGITUDE="$3"
DEBUG="${4:-false}"

# Check arguments
if [ -z "$BAR_NAME" ] || [ -z "$LATITUDE" ] || [ -z "$LONGITUDE" ]; then
    echo "Usage: $0 \"Bar Name\" latitude longitude [debug]"
    echo "  debug: set to 'true' for verbose output"
    exit 1
fi

# Format search query
QUERY=$(echo "$BAR_NAME bar near $LATITUDE,$LONGITUDE" | sed 's/ /+/g')
SEARCH_URL="https://www.google.com/maps/search/$QUERY"

echo "Searching for: $BAR_NAME"
echo "URL: $SEARCH_URL"

# Set user agent
USER_AGENT="Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/91.0.4472.124 Safari/537.36"

# Create temporary file for HTML content
TMP_HTML=$(mktemp)

echo "Fetching HTML content..."

# Fetch the HTML content
curl -s -A "$USER_AGENT" "$SEARCH_URL" > "$TMP_HTML"

# Check for HTTP errors
if [ $? -ne 0 ]; then
    echo "Failed to fetch URL"
    rm "$TMP_HTML"
    exit 1
fi

echo "HTML content downloaded ($(wc -l < "$TMP_HTML") lines)"

# Show sample of the HTML if debug is enabled
if [ "$DEBUG" = "true" ]; then
    echo "HTML sample (first 20 lines):"
    head -n 20 "$TMP_HTML"
    echo "-----"
fi

# Extract image URLs using different patterns
echo "Searching for image URLs..."

# Try Google Street View / User images
echo "Trying pattern 1: Google Street View / User images"
IMAGE_URL=$(grep -o '"https://lh[0-9]\+\.googleusercontent\.com/[^"]\+"' "$TMP_HTML" | sed 's/"//g' | head -1)

# If not found, try Places API photos
if [ -z "$IMAGE_URL" ]; then
    echo "Trying pattern 2: Places API photos"
    IMAGE_URL=$(grep -o '"https://maps\.googleapis\.com/maps/api/place/js/PhotoService[^"]\+"' "$TMP_HTML" | sed 's/"//g' | head -1)
fi

# If not found, try Direct Google Maps photos
if [ -z "$IMAGE_URL" ]; then
    echo "Trying pattern 3: Direct Google Maps photos"
    IMAGE_URL=$(grep -o '"https://www\.google\.com/maps/place/photo[^"]\+"' "$TMP_HTML" | sed 's/"//g' | head -1)
fi

# If not found, try Street view pixels
if [ -z "$IMAGE_URL" ]; then
    echo "Trying pattern 4: Street view pixels"
    IMAGE_URL=$(grep -o '"https://streetviewpixels[^"]\+"' "$TMP_HTML" | sed 's/"//g' | head -1)
fi

# If not found, try OG image meta tag
if [ -z "$IMAGE_URL" ]; then
    echo "Trying pattern 5: OG image meta tag"
    IMAGE_URL=$(grep -o '"og:image"[[:space:]]\+content="[^"]\+"' "$TMP_HTML" | sed 's/.*content="\([^"]\+\)".*/\1/g' | head -1)
fi

# If not found, try JSON image URLs
if [ -z "$IMAGE_URL" ]; then
    echo "Trying pattern 6: JSON image URLs"
    IMAGE_URL=$(grep -o '"image":[[:space:]]*"[^"]\+"' "$TMP_HTML" | sed 's/.*"image":[[:space:]]*"\([^"]\+\)".*/\1/g' | head -1)
fi

# If not found, try a generic pattern for image URLs
if [ -z "$IMAGE_URL" ]; then
    echo "Trying generic pattern for any image URLs"
    IMAGE_URL=$(grep -o 'https://[^"]*\.\(jpg\|jpeg\|png\)' "$TMP_HTML" | head -1)
fi

# Clean up temporary file
rm "$TMP_HTML"

# Output the result
if [ -n "$IMAGE_URL" ]; then
    echo "Found image URL:"
    echo "$IMAGE_URL"
    
    # Create output directory if it doesn't exist
    mkdir -p images
    
    # Download the image
    IMAGE_FILE="images/$(echo "$BAR_NAME" | sed 's/[^a-zA-Z0-9]/_/g').jpg"
    echo "Downloading to $IMAGE_FILE..."
    curl -s -A "$USER_AGENT" -o "$IMAGE_FILE" "$IMAGE_URL"
    
    if [ $? -eq 0 ]; then
        echo "Image downloaded successfully!"
        echo "Path: $IMAGE_FILE"
    else
        echo "Failed to download image"
    fi
else
    echo "No image URL found"
    echo "Try using more specific bar name or check if Google Maps has changed its structure"
fi 