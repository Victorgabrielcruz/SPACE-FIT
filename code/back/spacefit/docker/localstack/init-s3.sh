#!/bin/sh
set -eu

catalog_bucket="${SPACEFIT_CATALOG_IMAGES_S3_BUCKET:-spacefit-local-images}"
storefront_bucket="${SPACEFIT_STOREFRONT_MEDIA_S3_BUCKET:-spacefit-local-storefront-media}"

for bucket in "$catalog_bucket" "$storefront_bucket"; do
  if ! awslocal s3api head-bucket --bucket "$bucket" >/dev/null 2>&1; then
    awslocal s3api create-bucket --bucket "$bucket" >/dev/null
  fi
  awslocal s3api put-bucket-encryption --bucket "$bucket" --server-side-encryption-configuration \
    '{"Rules":[{"ApplyServerSideEncryptionByDefault":{"SSEAlgorithm":"AES256"}}]}' >/dev/null
  awslocal s3api put-public-access-block --bucket "$bucket" --public-access-block-configuration \
    BlockPublicAcls=true,IgnorePublicAcls=true,BlockPublicPolicy=true,RestrictPublicBuckets=true >/dev/null
done
