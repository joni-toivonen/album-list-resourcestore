(ns album-list-resourcestore.discogs
  (:require [clj-http.client :as client]
            [environ.core :refer [env]]
            [cheshire.core :as cheshire :refer :all]))

(defn- discogs-headers []
  (let [token (env :discogs-token)]
    (cond-> {"User-Agent" "album-list-resourcestore"
             "Accept" "application/json"}
      (seq token) (assoc "Authorization" (str "Discogs token=" token)))))

(defn get-resource [url]
  (let [search-result (cheshire/parse-string (:body (client/get url {:headers (discogs-headers)})))]
    {:name (get search-result "title")
     :label (get (first (get search-result "labels")) "name")
     :year (get search-result "year")
     :songs (mapv #(get % "title") (get search-result "tracklist"))}))

(defn get-album-data [data]
  (let [result (first (get data "results"))]
    (if (contains? result "resource_url")
      (get-resource (get result "resource_url"))
      [])))

(defn search [barcode]
  (let [search-result (client/get "https://api.discogs.com/database/search"
                                  {:query-params {"q" barcode}
                                   :headers (discogs-headers)})]
    (cond
      (= (:status search-result) 200) (get-album-data (cheshire/parse-string
                                                       (:body search-result)))
      :else [])))
