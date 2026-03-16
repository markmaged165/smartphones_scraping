# Noon E-Commerce Web Scraper: Apple Smartphone Market Data

## 📌 Project Overview
An automated web scraping pipeline built in Python to extract unstructured e-commerce data from **Noon Egypt**, transforming it into a structured, analytical dataset. This project specifically targets the Apple smartphones category, demonstrating the ability to bypass pagination, parse complex commercial HTML DOM structures, and clean localized text data for competitive pricing analysis.

## 🛠️ Tech Stack
* **Language:** Python
* **Extraction:** BeautifulSoup (bs4), Requests
* **Target Domain:** Noon.com (Egypt localized site)
* **Data Engineering:** Pandas, NumPy
* **Output:** CSV / Relational Database format

## 🚀 Key Features
* **Automated Pagination Handling:** Systematically iterates through multiple pages of Noon's Apple smartphone search results without manual intervention.
* **Robust HTML Parsing:** Uses targeted CSS selectors and `try/except` blocks to handle Noon's dynamic product cards, ensuring missing data fields (e.g., missing ratings or promotional badges) do not crash the pipeline.
* **Data Cleaning & Normalization:** Converts localized string prices (e.g., extracting integers from "EGP 45,000") into clean numerical data and standardizes iPhone storage and specification formats.

## 📂 Output
The script generates a clean `.csv` file containing: `Brand`, `Model`, `Price (EGP)`, `Specifications`, and `Customer Ratings`, delivering a dataset ready for immediate ingestion into an ETL pipeline or commercial pricing dashboard.
