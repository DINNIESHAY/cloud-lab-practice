import argparse
import os
import sys
import mimetypes
from botocore.exceptions import ClientError
import boto3
from uuid6 import uuid7


def create_client():
    return boto3.client(
        "s3",
        endpoint_url="https://storage.yandexcloud.net",
        region_name="ru-central1",
        aws_access_key_id=os.environ["AWS_ACCESS_KEY_ID"],
        aws_secret_access_key=os.environ["AWS_SECRET_ACCESS_KEY"],
    )


def add_album(s3, bucket, album_name):
    album_id = str(uuid7())

    s3.put_object(
        Bucket=bucket,
        Key=f"albums/{album_id}",
        Body=album_name.encode("utf-8"),
    )


def list_albums(s3, bucket):
    paginator = s3.get_paginator("list_objects_v2")

    for page in paginator.paginate(Bucket=bucket, Prefix="albums/"):
        for obj in page.get("Contents", []):
            key = obj["Key"]
            album_id = key.removeprefix("albums/")

            response = s3.get_object(Bucket=bucket, Key=key)
            album_name = response["Body"].read().decode("utf-8")

            print(f"{album_id}\t{album_name}")


def require_album(s3, bucket, album_id):
    try:
        s3.head_object(
            Bucket=bucket,
            Key=f"albums/{album_id}",
        )
    except ClientError as error:
        if error.response["Error"]["Code"] in ("404", "NoSuchKey", "NotFound"):
            raise ValueError(f"Альбом {album_id} не найден") from None
        raise


def add_photo(s3, meta_bucket, photos_bucket, album_id, photo_name, path):
    if not os.path.isfile(path):
        raise ValueError(f"Файл {path} не найден")

    require_album(s3, meta_bucket, album_id)

    photo_id = str(uuid7())

    content_type = mimetypes.guess_type(path)[0] or "application/octet-stream"

    s3.upload_file(
        path,
        photos_bucket,
        f"photos/{photo_id}",
        ExtraArgs={"ContentType": content_type},
    )

    s3.put_object(
        Bucket=meta_bucket,
        Key=f"photos/{album_id}/{photo_id}",
        Body=photo_name.encode("utf-8"),
    )


def list_photos(s3, meta_bucket, photos_bucket, album_id):
    require_album(s3, meta_bucket, album_id)

    prefix = f"photos/{album_id}/"

    paginator = s3.get_paginator("list_objects_v2")

    for page in paginator.paginate(Bucket=meta_bucket, Prefix=prefix):
        for obj in page.get("Contents", []):
            key = obj["Key"]
            photo_id = key.removeprefix(prefix)

            response = s3.get_object(Bucket=meta_bucket, Key=key)
            photo_name = response["Body"].read().decode("utf-8")

            url = f"https://{photos_bucket}/photos/{photo_id}"

            print(f"{photo_id}\t{photo_name}\t{url}")


def delete_photo(s3, meta_bucket, photos_bucket, album_id, photo_id):
    require_album(s3, meta_bucket, album_id)

    meta_key = f"photos/{album_id}/{photo_id}"
    photo_key = f"photos/{photo_id}"

    try:
        s3.head_object(
            Bucket=meta_bucket,
            Key=meta_key,
        )
    except ClientError as error:
        if error.response["Error"]["Code"] in ("404", "NoSuchKey", "NotFound"):
            raise ValueError(f"Фотография {photo_id} не найдена") from None
        raise

    s3.delete_object(Bucket=photos_bucket, Key=photo_key)
    s3.delete_object(Bucket=meta_bucket, Key=meta_key)


def delete_album(s3, meta_bucket, photos_bucket, album_id):
    require_album(s3, meta_bucket, album_id)

    prefix = f"photos/{album_id}/"

    paginator = s3.get_paginator("list_objects_v2")
    photo_ids = []

    for page in paginator.paginate(Bucket=meta_bucket, Prefix=prefix):
        for obj in page.get("Contents", []):
            photo_id = obj["Key"].removeprefix(prefix)
            photo_ids.append(photo_id)

    for photo_id in photo_ids:
        delete_photo(s3, meta_bucket, photos_bucket, album_id, photo_id)

    s3.delete_object(
        Bucket=meta_bucket,
        Key=f"albums/{album_id}",
    )


def main():
    parser = argparse.ArgumentParser(
        prog="cloudphoto",
        allow_abbrev=False,
    )

    commands = parser.add_mutually_exclusive_group(required=True)

    commands.add_argument("--add-album", metavar="NAME")
    commands.add_argument("--list-albums", action="store_true")
    commands.add_argument(
        "--add-photo",
        nargs=3,
        metavar=("ALBUM_ID", "PHOTO_NAME", "PATH"),
    )
    commands.add_argument("--list-photos", metavar="ALBUM_ID")
    commands.add_argument(
        "--delete-photo",
        nargs=2,
        metavar=("ALBUM_ID", "PHOTO_ID"),
    )

    commands.add_argument(
        "--delete-album",
        metavar="ALBUM_ID",
    )

    args = parser.parse_args()

    try:
        s3 = create_client()
        meta_bucket = os.environ["META_BUCKET"]
        photos_bucket = os.environ["PHOTOS_BUCKET"]

        if args.add_album is not None:
            add_album(s3, meta_bucket, args.add_album)
        elif args.list_albums:
            list_albums(s3, meta_bucket)
        elif args.add_photo is not None:
            add_photo(s3, meta_bucket, photos_bucket, *args.add_photo)
        elif args.list_photos is not None:
            list_photos(s3, meta_bucket, photos_bucket, args.list_photos)
        elif args.delete_photo is not None:
            delete_photo(s3, meta_bucket, photos_bucket, *args.delete_photo)
        elif args.delete_album is not None:
            delete_album(s3, meta_bucket, photos_bucket, args.delete_album)

        return 0

    except Exception as error:
        print(f"Ошибка: {error}", file=sys.stderr)
        return 1


if __name__ == "__main__":
    sys.exit(main())
