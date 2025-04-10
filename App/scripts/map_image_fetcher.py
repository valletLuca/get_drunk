#!/usr/bin/env python3
"""
Map Image Fetcher - A script to fetch bar images from Google Search
This is a more reliable alternative to directly scraping Google Maps

Requirements:
- Python 3.6+
- requests
- BeautifulSoup4

Usage: python map_image_fetcher.py "Bar Name" latitude longitude
"""

import argparse
import json
import os
import re
import sys
import time
import urllib.parse
from datetime import datetime

try:
    import requests
    from bs4 import BeautifulSoup
except ImportError:
    print("Required dependencies not found. Please install with:")
    print("pip install requests beautifulsoup4")
    sys.exit(1)

# Constants
USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/91.0.4472.124 Safari/537.36"
HEADERS = {
    "User-Agent": USER_AGENT,
    "Accept": "text/html,application/xhtml+xml,application/xml;q=0.9,image/webp,*/*;q=0.8",
    "Accept-Language": "en-US,en;q=0.5",
    "Accept-Encoding": "gzip, deflate, br",
    "Connection": "keep-alive",
    "Upgrade-Insecure-Requests": "1",
    "Cache-Control": "max-age=0"
}

def create_output_dir():
    """Create output directory for images"""
    output_dir = os.path.join(os.path.dirname(os.path.abspath(__file__)), "images")
    os.makedirs(output_dir, exist_ok=True)
    return output_dir

def sanitize_filename(name):
    """Convert name to a valid filename"""
    return re.sub(r'[^\w\-_\.]', '_', name)

def fetch_bar_image_from_image_search(bar_name, latitude, longitude, debug=False):
    """
    Fetch an image of a bar using Google Image Search
    
    Args:
        bar_name (str): Name of the bar
        latitude (float): Latitude for location context
        longitude (float): Longitude for location context
        debug (bool): Whether to print debug information
        
    Returns:
        tuple: (success, image_path or error_message)
    """
    print(f"Searching for images of: {bar_name}")
    
    # Try multiple search queries for better results
    queries = [
        f"{bar_name} bar",  # Simple search
        f"{bar_name} irish pub",  # If it's a pub
        f"{bar_name} bar exterior",  # Exterior shots
        f"{bar_name} bar interior"  # Interior shots
    ]
    
    # Try each query until we find a good image
    for query in queries:
        escaped_query = urllib.parse.quote(query)
        search_url = f"https://www.google.com/search?q={escaped_query}&tbm=isch"
        
        print(f"Trying search with: {query}")
        print(f"URL: {search_url}")
        
        try:
            # Fetch search results with retry logic
            max_retries = 3
            for attempt in range(max_retries):
                try:
                    response = requests.get(search_url, headers=HEADERS, timeout=15)
                    response.raise_for_status()
                    break
                except requests.exceptions.RequestException as e:
                    if attempt < max_retries - 1:
                        print(f"Attempt {attempt+1} failed, retrying... ({str(e)})")
                        time.sleep(2)  # Wait before retry
                    else:
                        raise
            
            if debug:
                print(f"Response status: {response.status_code}")
                print(f"Response size: {len(response.text)} bytes")
                
                # Save HTML for debugging
                with open(f"debug_{sanitize_filename(query)}.html", "w", encoding="utf-8") as f:
                    f.write(response.text)
                print(f"Saved HTML to debug_{sanitize_filename(query)}.html")
            
            # Parse HTML
            soup = BeautifulSoup(response.text, 'html.parser')
            
            # METHOD 1: Direct image tags
            if debug:
                print("Trying method 1: Direct image tags")
            
            image_url = None
            imgs = soup.find_all('img')
            
            # Filter out small images and Google UI elements
            valid_images = []
            for img in imgs:
                src = img.get('src', '')
                if src.startswith('http') and 'gstatic.com' not in src and 'google.com/images' not in src:
                    try:
                        # Check if it has reasonable dimensions (if available)
                        width = int(img.get('width', 0))
                        height = int(img.get('height', 0))
                        if width >= 100 and height >= 100:
                            valid_images.append(src)
                            if debug:
                                print(f"Found valid image: {src} ({width}x{height})")
                    except (ValueError, TypeError):
                        # If dimensions aren't available, consider it if it's not tiny
                        if len(src) > 200:  # Long URLs usually indicate full images
                            valid_images.append(src)
                            if debug:
                                print(f"Found valid image (no dimensions): {src}")
            
            if valid_images:
                image_url = valid_images[0]
                if debug:
                    print(f"Selected image URL: {image_url}")
            
            # METHOD 2: JSON data extraction
            if not image_url and debug:
                print("Trying method 2: JSON data extraction")
            
            # Look for JSON data in script tags
            for script in soup.find_all('script'):
                if not script.string:
                    continue
                
                # Try to find JSON data
                json_matches = re.findall(r'(\{\".*?data:.*?\})', script.string)
                for json_str in json_matches:
                    try:
                        # Look for image URLs in the JSON-like content
                        img_matches = re.findall(r'\"(https://[^\"]+\.(?:jpg|jpeg|png|webp))\"', json_str)
                        filtered_matches = [url for url in img_matches 
                                           if 'gstatic.com' not in url and 
                                           'googleapis.com' not in url and
                                           'google.com' not in url]
                        
                        if filtered_matches:
                            image_url = filtered_matches[0]
                            if debug:
                                print(f"Found image URL in JSON: {image_url}")
                            break
                    except Exception as e:
                        if debug:
                            print(f"Error parsing JSON: {str(e)}")
                
                if image_url:
                    break
            
            # METHOD 3: Look for all image URLs in the page
            if not image_url:
                if debug:
                    print("Trying method 3: Generic image URL extraction")
                
                # Find all URLs that look like images
                all_img_urls = re.findall(r'\"(https://[^\"]+\.(?:jpg|jpeg|png|webp))\"', response.text)
                
                # Filter out Google UI images
                filtered_urls = [url for url in all_img_urls 
                                if 'gstatic.com' not in url and 
                                'googleapis.com' not in url and
                                'google.com' not in url]
                
                if filtered_urls:
                    # Prefer larger images (usually have longer URLs)
                    filtered_urls.sort(key=len, reverse=True)
                    image_url = filtered_urls[0]
                    if debug:
                        print(f"Found image URL using generic extraction: {image_url}")
            
            # If we found an image, download it
            if image_url:
                output_dir = create_output_dir()
                sanitized_name = sanitize_filename(bar_name)
                timestamp = datetime.now().strftime("%Y%m%d_%H%M%S")
                image_filename = f"{sanitized_name}_{timestamp}.jpg"
                image_path = os.path.join(output_dir, image_filename)
                
                print(f"Downloading image to: {image_path}")
                
                # Download the image
                try:
                    img_response = requests.get(image_url, headers=HEADERS, stream=True, timeout=10)
                    img_response.raise_for_status()
                    
                    with open(image_path, 'wb') as f:
                        for chunk in img_response.iter_content(chunk_size=8192):
                            f.write(chunk)
                    
                    print(f"Image successfully downloaded: {image_path}")
                    return True, image_path
                except Exception as e:
                    print(f"Error downloading image: {str(e)}")
                    # Continue to next query instead of returning
        
        except Exception as e:
            print(f"Error with query '{query}': {str(e)}")
            # Continue to next query
    
    # If we've tried all queries and failed, return an error
    return False, "Failed to find any suitable images"

def fetch_bar_image_duckduckgo(bar_name, debug=False):
    """
    Fetch an image using DuckDuckGo (as a fallback)
    """
    print(f"Falling back to DuckDuckGo for: {bar_name}")
    
    query = f"{bar_name} bar"
    escaped_query = urllib.parse.quote(query)
    search_url = f"https://duckduckgo.com/?q={escaped_query}&iax=images&ia=images"
    
    try:
        response = requests.get(search_url, headers=HEADERS, timeout=10)
        response.raise_for_status()
        
        if debug:
            print(f"DDG Response status: {response.status_code}")
            print(f"DDG Response size: {len(response.text)} bytes")
        
        # Look for image URLs
        image_urls = re.findall(r'"image":"([^"]+\.(?:jpg|jpeg|png|webp))"', response.text)
        
        if image_urls:
            image_url = image_urls[0].replace('\\', '')
            
            output_dir = create_output_dir()
            sanitized_name = sanitize_filename(bar_name)
            timestamp = datetime.now().strftime("%Y%m%d_%H%M%S")
            image_filename = f"{sanitized_name}_ddg_{timestamp}.jpg"
            image_path = os.path.join(output_dir, image_filename)
            
            print(f"Downloading DDG image to: {image_path}")
            
            img_response = requests.get(image_url, headers=HEADERS, timeout=10)
            img_response.raise_for_status()
            
            with open(image_path, 'wb') as f:
                f.write(img_response.content)
            
            print(f"DDG image successfully downloaded: {image_path}")
            return True, image_path
        
        return False, "No images found in DuckDuckGo"
        
    except Exception as e:
        return False, f"DuckDuckGo error: {str(e)}"

def main():
    parser = argparse.ArgumentParser(description='Fetch bar images from Google or DuckDuckGo')
    parser.add_argument('bar_name', help='Name of the bar')
    parser.add_argument('latitude', type=float, help='Latitude coordinate')
    parser.add_argument('longitude', type=float, help='Longitude coordinate')
    parser.add_argument('--debug', action='store_true', help='Enable debug output')
    parser.add_argument('--use-ddg', action='store_true', help='Use DuckDuckGo instead of Google')
    
    args = parser.parse_args()
    
    # Try Google Image Search first
    if not args.use_ddg:
        success, result = fetch_bar_image_from_image_search(args.bar_name, args.latitude, args.longitude, args.debug)
        
        # If Google fails, try DuckDuckGo as fallback
        if not success:
            print("Google Image Search failed. Trying DuckDuckGo as fallback...")
            success, result = fetch_bar_image_duckduckgo(args.bar_name, args.debug)
    else:
        # If requested, use only DuckDuckGo
        success, result = fetch_bar_image_duckduckgo(args.bar_name, args.debug)
    
    if not success:
        print(f"Failed: {result}")
        sys.exit(1)
    
    print(f"Final image path: {result}")
    sys.exit(0)

if __name__ == "__main__":
    main() 