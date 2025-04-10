#!/usr/bin/env python3
"""
Local Image Provider - A script to provide pub/bar images from a local database
This is a more reliable alternative to scraping, where we use free stock images

Usage: python local_image_provider.py "Bar Name" [--download] [--count N]
"""

import argparse
import json
import os
import random
import re
import sys
import urllib.parse
from pathlib import Path

try:
    import requests
except ImportError:
    print("Required dependencies not found. Please install with:")
    print("pip install requests")
    sys.exit(1)

# Constants
USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/91.0.4472.124 Safari/537.36"
HEADERS = {
    "User-Agent": USER_AGENT,
    "Accept": "text/html,application/xhtml+xml,application/xml;q=0.9,image/webp,*/*;q=0.8"
}

# List of free stock image URLs for bars/pubs
# These are from Unsplash and other free stock image sites
STOCK_IMAGES = [
    # Irish pubs exterior
    "https://images.unsplash.com/photo-1577999499505-11b01910f42d",  # Irish pub exterior
    "https://images.unsplash.com/photo-1582874405457-a9861de302ea",  # Irish pub entrance
    "https://images.unsplash.com/photo-1583823649287-fa83dddf868d",  # Pub facade
    
    # Irish pubs interior
    "https://images.unsplash.com/photo-1591842270892-36670dea0fea",  # Irish pub interior
    "https://images.unsplash.com/photo-1596736204770-a3c9970db039",  # Classic Irish pub
    "https://images.unsplash.com/photo-1546726747-9756d9b46a5d",  # Pub counter
    
    # General bars exterior 
    "https://images.unsplash.com/photo-1514933651103-005eec06c04b",  # Bar entrance
    "https://images.unsplash.com/photo-1507925673811-bdd6b411d574",  # Classic bar
    "https://images.unsplash.com/photo-1555396273-367ea4eb4db5",  # Modern bar exterior
    
    # General bars interior
    "https://images.unsplash.com/photo-1566417713940-fe7c737a9ef2",  # Bar interior
    "https://images.unsplash.com/photo-1572116469696-31de0f17cc34",  # Modern bar interior
    "https://images.unsplash.com/photo-1575444758702-4a6b9222336e",  # Bar counter
]

# Add parameters to URLs for better quality
STOCK_IMAGES = [f"{url}?q=80&w=800&auto=format&fit=crop" for url in STOCK_IMAGES]

def create_output_dir():
    """Create output directory for images"""
    output_dir = os.path.join(os.path.dirname(os.path.abspath(__file__)), "bar_images")
    os.makedirs(output_dir, exist_ok=True)
    return output_dir

def sanitize_filename(name):
    """Convert name to a valid filename"""
    return re.sub(r'[^\w\-_\.]', '_', name)

def download_stock_image(image_url, output_path):
    """Download a stock image to the specified path"""
    try:
        response = requests.get(image_url, headers=HEADERS, timeout=10, stream=True)
        response.raise_for_status()
        
        with open(output_path, 'wb') as f:
            for chunk in response.iter_content(chunk_size=8192):
                f.write(chunk)
        
        return True
    except Exception as e:
        print(f"Error downloading image: {str(e)}")
        return False

def get_bar_image(bar_name, download=False):
    """
    Get a bar image based on name from our local collection
    If download=True, we'll download a new image; otherwise we'll use an existing one
    
    Returns:
        str: Path to the image
    """
    # Create output directory
    output_dir = create_output_dir()
    sanitized_name = sanitize_filename(bar_name)
    
    # Create pattern for finding existing images for this bar
    pattern = f"{sanitized_name}_*.jpg"
    
    # Check if we already have images for this bar
    existing_images = list(Path(output_dir).glob(pattern))
    
    # If we have existing images and don't want to download, return one
    if existing_images and not download:
        # Pick a random image from available ones
        chosen_image = random.choice(existing_images)
        print(f"Using existing image: {chosen_image}")
        return str(chosen_image)
    
    # Download a new image
    # Pick a stock image based on bar name (for consistency)
    # Hash the bar name to get a consistent index
    name_hash = sum(ord(c) for c in bar_name)
    image_index = name_hash % len(STOCK_IMAGES)
    image_url = STOCK_IMAGES[image_index]
    
    # Create a filename with a random component to allow multiple images per bar
    import uuid
    random_id = uuid.uuid4().hex[:8]
    image_filename = f"{sanitized_name}_{random_id}.jpg"
    image_path = os.path.join(output_dir, image_filename)
    
    print(f"Downloading new image to: {image_path}")
    if download_stock_image(image_url, image_path):
        print(f"Image successfully downloaded")
        return image_path
    
    # If download failed but we have existing images, use one
    if existing_images:
        chosen_image = random.choice(existing_images)
        print(f"Download failed, using existing image: {chosen_image}")
        return str(chosen_image)
    
    # If everything failed, return None
    return None

def download_all_stock_images(count=1):
    """Download all stock images to build our local database"""
    output_dir = create_output_dir()
    
    for i, image_url in enumerate(STOCK_IMAGES):
        # Download multiple variations of each stock image
        for j in range(count):
            image_filename = f"stock_bar_{i+1}_{j+1}.jpg"
            image_path = os.path.join(output_dir, image_filename)
            
            print(f"Downloading stock image {i+1}/{len(STOCK_IMAGES)}, variation {j+1}/{count}: {image_path}")
            download_stock_image(image_url, image_path)
    
    print(f"Downloaded {len(STOCK_IMAGES) * count} stock images to {output_dir}")

def main():
    parser = argparse.ArgumentParser(description='Provide bar/pub images from local database')
    parser.add_argument('bar_name', nargs='?', help='Name of the bar')
    parser.add_argument('--download', action='store_true', help='Force download a new image')
    parser.add_argument('--download-all', action='store_true', help='Download all stock images')
    parser.add_argument('--count', type=int, default=1, help='Number of variations to download per stock image')
    
    args = parser.parse_args()
    
    if args.download_all:
        download_all_stock_images(args.count)
        return
    
    if not args.bar_name:
        parser.error("bar_name is required unless --download-all is specified")
    
    image_path = get_bar_image(args.bar_name, args.download)
    
    if image_path:
        print(f"Image path: {image_path}")
        sys.exit(0)
    else:
        print("Failed to get an image")
        sys.exit(1)

if __name__ == "__main__":
    main() 